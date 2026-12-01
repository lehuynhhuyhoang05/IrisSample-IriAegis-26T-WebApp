from __future__ import annotations

import argparse
import json
import sys
import time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import cv2
import numpy as np
import onnxruntime as ort
from onnxruntime.quantization import (
    CalibrationDataReader,
    CalibrationMethod,
    QuantFormat,
    QuantType,
    quantize_static,
)
from onnxruntime.quantization.shape_inference import quant_pre_process

from ai.alignment import align_face_112, extract_5pts_from_mediapipe
from ai.eval.dataset import load_lfw_official_pairs
from ai.eval.metrics import compute_roc_det, tar_at_far
from ai.pipeline import BiometricPipeline

ROOT = Path(__file__).resolve().parents[2]
DEFAULT_FP32_MODEL = ROOT / "ai" / "models" / "w600k_mbf.onnx"
DEFAULT_CACHE_MODELS = ROOT / "ai" / "eval" / ".cache" / "models"
DEFAULT_LFW_DIR = ROOT / "ai" / "eval" / "data" / "lfw"
DEFAULT_OUT = ROOT / "ai" / "eval" / "results" / "int8_quantization_eval.json"


def _preprocess_aligned_bgr(aligned_bgr: np.ndarray) -> np.ndarray:
    rgb = cv2.cvtColor(aligned_bgr, cv2.COLOR_BGR2RGB)
    return ((rgb.astype(np.float32) - 127.5) / 127.5).transpose(2, 0, 1)[np.newaxis, ...]


def _detect_and_align(pipe: BiometricPipeline, img_path: Path) -> np.ndarray | None:
    img_bgr = cv2.imread(str(img_path))
    if img_bgr is None:
        return None
    img_h, img_w = img_bgr.shape[:2]
    try:
        _, _, pts_5 = pipe.detect_single_face_with_landmarks(img_bgr)
    except Exception as exc:
        if getattr(exc, "code", None) != "MULTIPLE_FACES":
            return None
        faces = pipe.detect_all_faces_landmarks(img_bgr)
        if not faces:
            return None
        landmarks = min(
            faces,
            key=lambda lms: (
                (sum(lm.x for lm in lms) / len(lms) - 0.5) ** 2
                + (sum(lm.y for lm in lms) / len(lms) - 0.5) ** 2
            ),
        )
        pts_5 = extract_5pts_from_mediapipe(landmarks, img_w, img_h)
    return align_face_112(img_bgr, pts_5)


class _AlignedFaceReader(CalibrationDataReader):
    def __init__(self, input_name: str, tensors: list[np.ndarray]) -> None:
        self._input_name = input_name
        self._iter = iter(tensors)

    def get_next(self) -> dict[str, np.ndarray] | None:
        nxt = next(self._iter, None)
        if nxt is None:
            return None
        return {self._input_name: nxt}


def _new_cpu_session(model_path: Path, threads: int = 2) -> tuple[ort.InferenceSession, str, str]:
    opts = ort.SessionOptions()
    opts.intra_op_num_threads = threads
    opts.inter_op_num_threads = 1
    opts.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL
    sess = ort.InferenceSession(str(model_path), sess_options=opts, providers=["CPUExecutionProvider"])
    return sess, sess.get_inputs()[0].name, sess.get_outputs()[0].name


def _run_embeddings_and_latency(
    model_path: Path,
    tensors_by_key: dict[str, np.ndarray],
    ordered_keys: list[str],
    latency_sample_count: int = 200,
) -> tuple[dict[str, np.ndarray], dict[str, float]]:
    sess, in_name, out_name = _new_cpu_session(model_path, threads=2)
    sample_keys = ordered_keys[: min(latency_sample_count, len(ordered_keys))]

    # Warmup ONNX Runtime buffers
    for k in sample_keys[:10]:
        sess.run([out_name], {in_name: tensors_by_key[k]})

    crop_ms: list[float] = []
    for k in sample_keys:
        t0 = time.perf_counter()
        sess.run([out_name], {in_name: tensors_by_key[k]})
        crop_ms.append((time.perf_counter() - t0) * 1000.0)

    embs: dict[str, np.ndarray] = {}
    for k in ordered_keys:
        out = sess.run([out_name], {in_name: tensors_by_key[k]})[0][0].astype(np.float64)
        out /= float(np.linalg.norm(out)) + 1e-12
        embs[k] = out.astype(np.float32)

    lat_arr = np.asarray(crop_ms, dtype=np.float64)
    return embs, {
        "n_crops": int(lat_arr.size),
        "mean_ms": round(float(np.mean(lat_arr)), 3),
        "p50_ms": round(float(np.percentile(lat_arr, 50)), 3),
        "p95_ms": round(float(np.percentile(lat_arr, 95)), 3),
    }


def _eval_pairs(pairs, embs: dict[str, np.ndarray]) -> tuple[dict[str, float], int, int]:
    scores: list[float] = []
    labels: list[bool] = []
    skipped = 0
    for pair in pairs:
        ea = embs.get(str(pair.path_a))
        eb = embs.get(str(pair.path_b))
        if ea is None or eb is None:
            skipped += 1
            continue
        scores.append(float(np.dot(ea, eb)))
        labels.append(bool(pair.is_same))

    scores_np = np.asarray(scores, dtype=np.float64)
    labels_np = np.asarray(labels, dtype=bool)
    roc = compute_roc_det(scores_np, labels_np)
    tar_1e3, _ = tar_at_far(scores_np, labels_np, 1e-3, curve=roc)
    tar_1e2, _ = tar_at_far(scores_np, labels_np, 1e-2, curve=roc)
    return (
        {
            "eer_pct": round(float(roc["eer"] * 100.0), 4),
            "eer_threshold": round(float(roc["eer_threshold"]), 4),
            "auc_roc": round(float(roc["auc_roc"]), 6),
            "tar_at_far_1e_3_pct": round(float(tar_1e3 * 100.0), 3),
            "tar_at_far_1e_2_pct": round(float(tar_1e2 * 100.0), 3),
        },
        len(scores),
        skipped,
    )


def main() -> int:
    parser = argparse.ArgumentParser(description="Static INT8 QDQ quantization and 6,000-pair LFW validation for ArcFace")
    parser.add_argument("--fp32-model", default=str(DEFAULT_FP32_MODEL))
    parser.add_argument("--lfw-dir", default=str(DEFAULT_LFW_DIR))
    parser.add_argument("--calib-samples", type=int, default=200)
    parser.add_argument("--out", default=str(DEFAULT_OUT))
    args = parser.parse_args()

    fp32_path = Path(args.fp32_model)
    lfw_root = Path(args.lfw_dir) / "lfw"
    pairs_file = Path(args.lfw_dir) / "pairs.txt"
    if not fp32_path.is_file():
        raise FileNotFoundError(f"FP32 ONNX model not found: {fp32_path}")
    if not pairs_file.is_file():
        raise FileNotFoundError(f"LFW pairs.txt not found: {pairs_file}")

    DEFAULT_CACHE_MODELS.mkdir(parents=True, exist_ok=True)
    pre_path = DEFAULT_CACHE_MODELS / "w600k_mbf_pre.onnx"
    int8_path = DEFAULT_CACHE_MODELS / "w600k_mbf_int8.onnx"

    print(f"[quantize] Loading LFW official 6,000 pairs from {pairs_file}...", flush=True)
    pairs = load_lfw_official_pairs(lfw_root, pairs_file)
    unique_paths = sorted({p.path_a for p in pairs} | {p.path_b for p in pairs})
    print(f"[quantize] Detecting & aligning {len(unique_paths)} unique LFW images across 4 workers...", flush=True)

    pipe = BiometricPipeline()
    tensors_by_key: dict[str, np.ndarray] = {}
    t_align0 = time.perf_counter()
    with ThreadPoolExecutor(max_workers=4) as pool:
        aligned_list = list(pool.map(lambda p: _detect_and_align(pipe, p), unique_paths))
    for path, aligned in zip(unique_paths, aligned_list):
        if aligned is not None:
            tensors_by_key[str(path)] = _preprocess_aligned_bgr(aligned)
    ordered_keys = sorted(tensors_by_key)
    print(
        f"[quantize] Aligned {len(ordered_keys)}/{len(unique_paths)} faces in {time.perf_counter() - t_align0:.2f}s",
        flush=True,
    )

    calib_keys = ordered_keys[: min(args.calib_samples, len(ordered_keys))]
    calib_tensors = [tensors_by_key[k] for k in calib_keys]
    input_name = pipe._onnx_input_name

    print(f"[quantize] Preprocessing FP32 ONNX graph -> {pre_path}", flush=True)
    quant_pre_process(str(fp32_path), str(pre_path), skip_symbolic_shape=False)

    print(
        f"[quantize] Running static QDQ MinMax quantization on {len(calib_tensors)} aligned LFW crops -> {int8_path}",
        flush=True,
    )
    t_q0 = time.perf_counter()
    quantize_static(
        model_input=str(pre_path),
        model_output=str(int8_path),
        calibration_data_reader=_AlignedFaceReader(input_name, calib_tensors),
        quant_format=QuantFormat.QDQ,
        activation_type=QuantType.QUInt8,
        weight_type=QuantType.QInt8,
        calibrate_method=CalibrationMethod.MinMax,
    )
    quant_sec = round(time.perf_counter() - t_q0, 2)

    print("[quantize] Evaluating FP32 on LFW pairs & single-crop latency...", flush=True)
    fp32_embs, fp32_lat = _run_embeddings_and_latency(fp32_path, tensors_by_key, ordered_keys)
    fp32_metrics, n_eval, n_skip = _eval_pairs(pairs, fp32_embs)

    print("[quantize] Evaluating INT8 QDQ on identical aligned crops & LFW pairs...", flush=True)
    int8_embs, int8_lat = _run_embeddings_and_latency(int8_path, tensors_by_key, ordered_keys)
    int8_metrics, _, _ = _eval_pairs(pairs, int8_embs)

    cos_drift = [float(np.dot(fp32_embs[k], int8_embs[k])) for k in ordered_keys]
    fp32_mb = round(fp32_path.stat().st_size / (1024 * 1024), 2)
    int8_mb = round(int8_path.stat().st_size / (1024 * 1024), 2)
    delta_eer_pct = round(int8_metrics["eer_pct"] - fp32_metrics["eer_pct"], 4)
    gate_passed = abs(delta_eer_pct) <= 0.30

    report = {
        "fp32_model": str(fp32_path),
        "int8_model": str(int8_path),
        "quant_format": "QDQ (QUInt8 activations, QInt8 weights, MinMax)",
        "calibration_samples": len(calib_tensors),
        "quantization_sec": quant_sec,
        "model_size_mb": {
            "fp32": fp32_mb,
            "int8": int8_mb,
            "compression_ratio": round(fp32_mb / max(int8_mb, 1e-6), 2),
        },
        "single_crop_latency_ms": {
            "fp32": fp32_lat,
            "int8": int8_lat,
        },
        "lfw_verification": {
            "evaluated_pairs": n_eval,
            "skipped_pairs": n_skip,
            "fp32": fp32_metrics,
            "int8": int8_metrics,
            "delta_eer_pct": delta_eer_pct,
            "mean_fp32_vs_int8_embedding_cosine": round(float(np.mean(cos_drift)), 6),
            "min_fp32_vs_int8_embedding_cosine": round(float(np.min(cos_drift)), 6),
            "eer_gate_max_delta_pct": 0.30,
            "eer_gate_passed": gate_passed,
        },
    }
    out_path = Path(args.out)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(json.dumps(report, indent=2), encoding="utf-8")
    print(f"[quantize] Saved report -> {out_path}")
    print(
        f"  Size: FP32={fp32_mb}MB -> INT8={int8_mb}MB ({report['model_size_mb']['compression_ratio']}x) | "
        f"Crop P50: {fp32_lat['p50_ms']}ms -> {int8_lat['p50_ms']}ms | "
        f"LFW EER: {fp32_metrics['eer_pct']}% -> {int8_metrics['eer_pct']}% (delta={delta_eer_pct:+.4f}%, gate={gate_passed})"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
