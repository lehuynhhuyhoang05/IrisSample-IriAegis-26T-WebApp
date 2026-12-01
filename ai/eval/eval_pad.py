from __future__ import annotations

import argparse
import json
import time
from collections import defaultdict
from pathlib import Path
from typing import Any

import cv2
import numpy as np

from ai.eval.dataset import SampleRecord, load_manifest
from ai.eval.download_lfw import EVAL_ROOT
from ai.eval.metrics import compute_iso_pad_metrics
from ai.pipeline import BiometricPipeline, DEFAULT_PAD_THRESHOLD, _DEFAULT_PAD_PATH, liveness_crop_bounds

RESULTS_DIR = EVAL_ROOT / "results"
LOCAL_SANITY_DIR = Path(r"D:\Study\Project_HKDN\IrisSample-IriAegis-26T")


def _build_threshold_sweep(real_scores: list[float], labels: list[bool], pai_types: list[str], pids: list[str]) -> list[dict[str, Any]]:
    rows = []
    for tau in (0.108, 0.25, 0.40, 0.50, 0.65, 0.80):
        res = compute_iso_pad_metrics(real_scores, labels, pai_types, threshold=tau, person_ids=pids, n_boot=300)
        rows.append(
            {
                "threshold": tau,
                "apcer": res["apcer"],
                "bpcer": res["bpcer"],
                "acer": res["acer"],
                "apcer_by_pai": res["apcer_by_pai"],
            }
        )
    return rows


def evaluate_pad_manifest(records: list[SampleRecord], threshold: float = DEFAULT_PAD_THRESHOLD) -> dict[str, Any]:
    pipe = BiometricPipeline(embed_backend="arcface-onnx")

    real_scores: list[float] = []
    labels: list[bool] = []
    pai_types: list[str] = []
    person_ids: list[str] = []
    latencies_ms: list[float] = []
    fta_records: list[dict[str, str]] = []
    by_device: dict[str, int] = defaultdict(int)
    by_device_fta: dict[str, int] = defaultdict(int)

    for rec in records:
        by_device[rec.device] += 1
        img = cv2.imread(str(rec.path))
        if img is None:
            fta_records.append({"path": str(rec.path), "device": rec.device, "reason": "UNREADABLE_IMAGE"})
            by_device_fta[rec.device] += 1
            continue

        t0 = time.perf_counter()
        try:
            box, _, _ = pipe.detect_single_face_with_landmarks(img)
            img_h, img_w = img.shape[:2]
            pad_box = liveness_crop_bounds(box, img_w, img_h)
            pad_crop = img[pad_box.y : pad_box.y + pad_box.height, pad_box.x : pad_box.x + pad_box.width]
            pad_res = pipe.predict_pad_crop(pad_crop, threshold=threshold)
        except Exception as exc:
            fta_records.append({"path": rec.path.name, "device": rec.device, "reason": getattr(exc, "code", type(exc).__name__)})
            by_device_fta[rec.device] += 1
            continue
        latencies_ms.append((time.perf_counter() - t0) * 1000.0)

        real_scores.append(float(pad_res["real_score"]))
        labels.append(rec.label == "bonafide")
        pai_types.append(rec.pai_type)
        person_ids.append(rec.person_id)

    n_total = len(records)
    n_ok = len(real_scores)
    lat_arr = np.asarray(latencies_ms, dtype=np.float64) if latencies_ms else np.zeros(1)

    base: dict[str, Any] = {
        "pad_model": _DEFAULT_PAD_PATH.name,
        "n_samples_total": n_total,
        "n_samples_valid": n_ok,
        "fta_count": len(fta_records),
        "fta_rate": round(len(fta_records) / max(1, n_total), 6),
        "counts_by_device": dict(by_device),
        "fta_by_device": dict(by_device_fta),
        "latency_ms": {
            "p50": round(float(np.percentile(lat_arr, 50)), 2),
            "p95": round(float(np.percentile(lat_arr, 95)), 2),
            "mean": round(float(np.mean(lat_arr)), 2),
        },
        "fta_samples": fta_records,
    }

    has_bonafide = any(labels)
    has_attack = any(not y for y in labels)
    if has_bonafide and has_attack:
        iso = compute_iso_pad_metrics(
            real_scores=real_scores,
            labels=labels,
            pai_types=pai_types,
            threshold=threshold,
            person_ids=person_ids,
            n_boot=1000,
        )
        base["iso_30107_3"] = iso
        base["threshold_sweep"] = _build_threshold_sweep(real_scores, labels, pai_types, person_ids)
    else:
        scores_arr = np.asarray(real_scores, dtype=np.float64) if real_scores else np.zeros(0)
        base["iso_30107_3"] = None
        base["bonafide_only_summary"] = {
            "n_bonafide_valid": int(sum(labels)),
            "threshold": threshold,
            "bpcer": round(float(np.mean(scores_arr < threshold)), 6) if scores_arr.size else None,
            "real_score_min": round(float(scores_arr.min()), 4) if scores_arr.size else None,
            "real_score_mean": round(float(scores_arr.mean()), 4) if scores_arr.size else None,
            "real_score_max": round(float(scores_arr.max()), 4) if scores_arr.size else None,
            "note": "Bonafide-only sanity pass: collect attack samples (print / screen_replay) via track_b_manifest schema to compute APCER and ACER.",
        }

    return base


def _load_local_sanity_records() -> list[SampleRecord]:
    candidates = [
        ("debug_admin", "s1", "webcam_ref", LOCAL_SANITY_DIR / "debug-admin-ref.jpg"),
        ("debug_superadmin", "s1", "webcam_ref", LOCAL_SANITY_DIR / "debug-superadmin-ref.jpg"),
        ("local_capture", "s1", "webcam_live", LOCAL_SANITY_DIR / "face-capture-latest.jpg"),
    ]
    records = []
    for pid, sid, dev, path in candidates:
        if path.is_file():
            records.append(
                SampleRecord(
                    person_id=pid,
                    session_id=sid,
                    device=dev,
                    lighting="indoor",
                    label="bonafide",
                    pai_type="none",
                    path=path,
                )
            )
    return records


def main() -> None:
    parser = argparse.ArgumentParser(description="Track B ISO/IEC 30107-3 PAD evaluation harness.")
    parser.add_argument("--manifest", type=Path, help="Path to 7-column Track B CSV manifest.")
    parser.add_argument("--local-sanity", action="store_true", help="Run bonafide sanity check on local non-Git frames.")
    parser.add_argument("--threshold", type=float, default=DEFAULT_PAD_THRESHOLD, help="PAD decision threshold.")
    parser.add_argument("--output", type=Path, default=RESULTS_DIR / "track_b_pad.json", help="Output JSON report path.")
    args = parser.parse_args()

    if args.manifest:
        records = load_manifest(args.manifest, verify_files=True)
    elif args.local_sanity:
        records = _load_local_sanity_records()
        if not records:
            raise FileNotFoundError(f"No local sanity images found under {LOCAL_SANITY_DIR}")
    else:
        raise SystemExit("Specify --manifest <csv> or --local-sanity")

    report = evaluate_pad_manifest(records, threshold=args.threshold)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(report, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"[done] wrote {args.output}")
    print(json.dumps(report, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
