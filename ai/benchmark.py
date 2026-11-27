from __future__ import annotations

import json
import platform
import statistics
import time
from datetime import datetime, timezone
from pathlib import Path

import numpy as np

from ai.pipeline import DEFAULT_MATCH_THRESHOLD, DEFAULT_PAD_THRESHOLD, EMBEDDING_DIM, MODEL_VERSION, PAD_VERSION, BiometricPipeline


def _percentile(values: list[float], pct: float) -> float:
    ordered = sorted(values)
    idx = min(len(ordered) - 1, max(0, round((pct / 100.0) * (len(ordered) - 1))))
    return round(ordered[idx], 2)


def run_benchmark(iterations: int = 30) -> dict[str, object]:
    pipe = BiometricPipeline()
    rng = np.random.default_rng(2026)
    pad_crop = rng.integers(30, 220, size=(180, 180, 3), dtype=np.uint8)
    face_crop = rng.integers(30, 220, size=(160, 160, 3), dtype=np.uint8)
    frame = rng.integers(30, 220, size=(480, 640, 3), dtype=np.uint8)

    # Warmup
    for _ in range(3):
        pipe.predict_pad_crop(pad_crop)
        pipe.extract_embedding_crop(face_crop)
        try:
            pipe.detect_single_face(frame)
        except Exception:
            pass

    pad_ms: list[float] = []
    embed_ms: list[float] = []
    detect_ms: list[float] = []

    for _ in range(iterations):
        t0 = time.perf_counter()
        pipe.predict_pad_crop(pad_crop)
        pad_ms.append((time.perf_counter() - t0) * 1000.0)

        t1 = time.perf_counter()
        pipe.extract_embedding_crop(face_crop)
        embed_ms.append((time.perf_counter() - t1) * 1000.0)

        t2 = time.perf_counter()
        try:
            pipe.detect_single_face(frame)
        except Exception:
            pass
        detect_ms.append((time.perf_counter() - t2) * 1000.0)

    combined = [d + p + e for d, p, e in zip(detect_ms, pad_ms, embed_ms)]
    report = {
        "generated_at": datetime.now(timezone.utc).isoformat(),
        "environment": {
            "python": platform.python_version(),
            "platform": platform.platform(),
            "processor": platform.processor(),
        },
        "models": {
            "pad_version": PAD_VERSION,
            "embed_version": MODEL_VERSION,
            "embedding_dim": EMBEDDING_DIM,
            "pad_threshold": DEFAULT_PAD_THRESHOLD,
            "match_threshold": DEFAULT_MATCH_THRESHOLD,
            "hashes": pipe.hashes,
        },
        "iterations": iterations,
        "latency_ms": {
            "face_detect": {"mean": round(statistics.mean(detect_ms), 2), "p50": _percentile(detect_ms, 50), "p95": _percentile(detect_ms, 95)},
            "pad_minifasnetv2": {"mean": round(statistics.mean(pad_ms), 2), "p50": _percentile(pad_ms, 50), "p95": _percentile(pad_ms, 95)},
            "embed_mobilefacenet_192d": {"mean": round(statistics.mean(embed_ms), 2), "p50": _percentile(embed_ms, 50), "p95": _percentile(embed_ms, 95)},
            "end_to_end_inference": {"mean": round(statistics.mean(combined), 2), "p50": _percentile(combined, 50), "p95": _percentile(combined, 95)},
        },
    }
    out_path = Path(__file__).resolve().parent.parent / "docs" / "engineering" / "ai-baseline-report.json"
    out_path.write_text(json.dumps(report, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    return report


if __name__ == "__main__":
    result = run_benchmark()
    print(json.dumps(result, indent=2, ensure_ascii=False))
