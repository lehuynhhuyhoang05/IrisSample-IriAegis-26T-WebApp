from __future__ import annotations

import argparse
import json
import math
import random
import time
from pathlib import Path

import cv2
import mediapipe as mp
import numpy as np

from ai.alignment import align_face_112, extract_5pts_from_mediapipe
from ai.eval.dataset import load_lfw_official_pairs
from ai.eval.download_lfw import DATA_DIR, EVAL_ROOT, SFACE_PATH, resolve_lfw_images_root, sha256_file
from ai.pipeline import (
    MIN_FACE_PIXELS,
    BiometricPipeline,
    FaceBox,
    _DEFAULT_ONNX_EMBED_PATH,
    _DEFAULT_PAD_PATH,
    _DEFAULT_TFLITE_EMBED_PATH,
)

CACHE_DIR = EVAL_ROOT / ".cache"
NPZ_PATH = CACHE_DIR / "lfw_embeddings.npz"
META_PATH = CACHE_DIR / "lfw_extract_meta.json"


def _l2_normalize(vec: np.ndarray) -> np.ndarray:
    norm = float(np.linalg.norm(vec))
    if norm <= 1e-12 or not np.all(np.isfinite(vec)):
        return np.zeros_like(vec, dtype=np.float32)
    return (vec / norm).astype(np.float32)


def _gather_target_images(
    lfw_root: Path,
    max_multi_subjects: int = 500,
    max_single_subjects: int = 500,
    seed: int = 42,
) -> dict[str, Path]:
    """Collects all official LFW pair images + balanced multi/single-shot subjects for 1:N eval."""
    targets: dict[str, Path] = {}
    for pair_file in ("pairs.txt", "pairsDevTrain.txt", "pairsDevTest.txt"):
        fp = DATA_DIR / pair_file
        if fp.is_file():
            for p in load_lfw_official_pairs(lfw_root, fp):
                for path in (p.path_a, p.path_b):
                    rel = path.relative_to(lfw_root).as_posix()
                    targets[rel] = path

    multi_dirs: list[tuple[str, list[Path]]] = []
    single_dirs: list[tuple[str, list[Path]]] = []
    for person_dir in sorted(p for p in lfw_root.iterdir() if p.is_dir()):
        imgs = sorted(person_dir.glob("*.jpg"))
        if len(imgs) >= 2:
            multi_dirs.append((person_dir.name, imgs))
        elif len(imgs) == 1:
            single_dirs.append((person_dir.name, imgs))

    rng = random.Random(seed)
    rng.shuffle(multi_dirs)
    rng.shuffle(single_dirs)

    for _, imgs in multi_dirs[:max_multi_subjects]:
        for path in imgs:
            rel = path.relative_to(lfw_root).as_posix()
            targets[rel] = path
    for _, imgs in single_dirs[:max_single_subjects]:
        path = imgs[0]
        rel = path.relative_to(lfw_root).as_posix()
        targets[rel] = path

    return dict(sorted(targets.items()))


def extract_lfw(force: bool = False) -> Path:
    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    if NPZ_PATH.is_file() and META_PATH.is_file() and not force:
        print(f"[skip] LFW embedding cache already exists at {NPZ_PATH}")
        return NPZ_PATH

    lfw_root = resolve_lfw_images_root(DATA_DIR)
    if not SFACE_PATH.is_file():
        raise FileNotFoundError(f"SFace model not found at {SFACE_PATH}; run ai.eval.download_lfw first")

    targets = _gather_target_images(lfw_root)
    rel_paths = list(targets.keys())
    n_total = len(rel_paths)
    print(f"[extract] Extracting 4 models on {n_total} unique LFW images...")

    pipe_192 = BiometricPipeline(embed_backend="mobilefacenet-tflite")
    pipe_512 = BiometricPipeline(embed_backend="arcface-onnx")
    sface = cv2.FaceRecognizerSF.create(str(SFACE_PATH), "")

    emb_192_raw = np.zeros((n_total, 192), dtype=np.float32)
    emb_192_aln = np.zeros((n_total, 192), dtype=np.float32)
    emb_sface = np.zeros((n_total, 128), dtype=np.float32)
    emb_arcface = np.zeros((n_total, 512), dtype=np.float32)
    valid_mask = np.zeros(n_total, dtype=bool)
    person_ids: list[str] = []

    lat_detect: list[float] = []
    lat_192: list[float] = []
    lat_sface: list[float] = []
    lat_arcface: list[float] = []
    no_face_count = 0
    multi_face_resolved_count = 0

    for idx, rel in enumerate(rel_paths):
        img_path = targets[rel]
        person_ids.append(img_path.parent.name)
        img_bgr = cv2.imread(str(img_path))
        if img_bgr is None:
            no_face_count += 1
            continue

        t0 = time.perf_counter()
        try:
            box, _, pts_5 = pipe_512.detect_single_face_with_landmarks(img_bgr)
        except Exception as exc:
            if getattr(exc, "code", None) != "MULTIPLE_FACES":
                no_face_count += 1
                continue
            # LFW target identity is always the center-most face in multi-person press photos.
            img_h, img_w = img_bgr.shape[:2]
            rgb = np.ascontiguousarray(cv2.cvtColor(img_bgr, cv2.COLOR_BGR2RGB))
            res = pipe_512._landmarker.detect(mp.Image(image_format=mp.ImageFormat.SRGB, data=rgb))
            faces = res.face_landmarks or []
            if not faces:
                no_face_count += 1
                continue
            landmarks = min(
                faces,
                key=lambda lms: (
                    (sum(lm.x for lm in lms) / len(lms) - 0.5) ** 2
                    + (sum(lm.y for lm in lms) / len(lms) - 0.5) ** 2
                ),
            )
            xs = [lm.x * img_w for lm in landmarks]
            ys = [lm.y * img_h for lm in landmarks]
            raw_x0, raw_x1 = min(xs), max(xs)
            raw_y0, raw_y1 = min(ys), max(ys)
            x0 = max(0, int(math.floor(raw_x0 - 0.08 * (raw_x1 - raw_x0))))
            y0 = max(0, int(math.floor(raw_y0 - 0.15 * (raw_y1 - raw_y0))))
            x1 = min(img_w, int(math.ceil(raw_x1 + 0.08 * (raw_x1 - raw_x0))))
            y1 = min(img_h, int(math.ceil(raw_y1 + 0.08 * (raw_y1 - raw_y0))))
            if min(x1 - x0, y1 - y0) < MIN_FACE_PIXELS:
                no_face_count += 1
                continue
            box = FaceBox(x0, y0, x1 - x0, y1 - y0)
            pts_5 = extract_5pts_from_mediapipe(landmarks, img_w, img_h)
            multi_face_resolved_count += 1
        lat_detect.append((time.perf_counter() - t0) * 1000.0)

        crop_raw = img_bgr[box.y : box.y + box.height, box.x : box.x + box.width]
        aligned_112 = align_face_112(img_bgr, pts_5)

        t1 = time.perf_counter()
        v192_raw = pipe_192.extract_embedding_crop(crop_raw)
        v192_aln = pipe_192.extract_embedding_crop(aligned_112)
        lat_192.append((time.perf_counter() - t1) * 500.0)  # avg per inference

        t2 = time.perf_counter()
        feat_sf = sface.feature(aligned_112).reshape(-1)
        lat_sface.append((time.perf_counter() - t2) * 1000.0)

        t3 = time.perf_counter()
        v512 = pipe_512.extract_embedding_crop(aligned_112)
        lat_arcface.append((time.perf_counter() - t3) * 1000.0)

        emb_192_raw[idx] = _l2_normalize(np.asarray(v192_raw, dtype=np.float32))
        emb_192_aln[idx] = _l2_normalize(np.asarray(v192_aln, dtype=np.float32))
        emb_sface[idx] = _l2_normalize(np.asarray(feat_sf, dtype=np.float32))
        emb_arcface[idx] = _l2_normalize(np.asarray(v512, dtype=np.float32))
        valid_mask[idx] = True

        if (idx + 1) % 1000 == 0 or idx + 1 == n_total:
            ok_cnt = int(valid_mask[: idx + 1].sum())
            print(f"  progress: {idx + 1}/{n_total} (valid={ok_cnt}, fta={(idx + 1) - ok_cnt})")

    np.savez_compressed(
        NPZ_PATH,
        rel_paths=np.asarray(rel_paths),
        person_ids=np.asarray(person_ids),
        valid_mask=valid_mask,
        emb_192_raw=emb_192_raw,
        emb_192_aln=emb_192_aln,
        emb_sface=emb_sface,
        emb_arcface=emb_arcface,
    )

    def _lat_stats(arr: list[float]) -> dict[str, float]:
        if not arr:
            return {"p50_ms": 0.0, "p95_ms": 0.0, "mean_ms": 0.0}
        a = np.asarray(arr, dtype=np.float64)
        return {
            "p50_ms": round(float(np.percentile(a, 50)), 2),
            "p95_ms": round(float(np.percentile(a, 95)), 2),
            "mean_ms": round(float(np.mean(a)), 2),
        }

    fta_count = int((~valid_mask).sum())
    meta = {
        "n_images_total": n_total,
        "n_valid": int(valid_mask.sum()),
        "fta_count": fta_count,
        "fta_rate": round(fta_count / max(1, n_total), 6),
        "no_face_or_small_count": no_face_count,
        "multi_face_center_resolved_count": multi_face_resolved_count,
        "latency_ms": {
            "mediapipe_detect_landmarks": _lat_stats(lat_detect),
            "mobilefacenet_192d_tflite": _lat_stats(lat_192),
            "opencv_sface_128d": _lat_stats(lat_sface),
            "arcface_w600k_mbf_512d": _lat_stats(lat_arcface),
        },
        "model_hashes": {
            "arcface_w600k_mbf_sha256": sha256_file(_DEFAULT_ONNX_EMBED_PATH),
            "mobilefacenet_tflite_sha256": sha256_file(_DEFAULT_TFLITE_EMBED_PATH),
            "sface_onnx_sha256": sha256_file(SFACE_PATH),
            "pad_minifasnet_sha256": sha256_file(_DEFAULT_PAD_PATH),
        },
    }
    META_PATH.write_text(json.dumps(meta, indent=2), encoding="utf-8")
    print(f"[done] saved {NPZ_PATH} and {META_PATH} (FTA={fta_count}/{n_total})")
    return NPZ_PATH


def main() -> None:
    parser = argparse.ArgumentParser(description="Extract LFW embeddings once for all 4 Track A models.")
    parser.add_argument("--force", action="store_true", help="Recompute embedding cache even if present.")
    args = parser.parse_args()
    extract_lfw(force=args.force)


if __name__ == "__main__":
    main()
