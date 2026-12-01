from __future__ import annotations

import argparse
import ctypes
import json
import os
import platform
import statistics
import time
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from pathlib import Path

import cv2
import matplotlib
import numpy as np

matplotlib.use("Agg")
import matplotlib.pyplot as plt  # noqa: E402

from ai.alignment import align_face_112
from ai.pipeline import (
    DEFAULT_MATCH_THRESHOLD,
    DEFAULT_PAD_THRESHOLD,
    EMBEDDING_DIM,
    MODEL_VERSION,
    PAD_VERSION,
    BiometricPipeline,
)
from ai.quality import assess_face_quality

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_SYSTEMS_OUT = ROOT / "ai" / "eval" / "results" / "systems_inference_benchmark.json"
DEFAULT_BASELINE_OUT = ROOT / "docs" / "engineering" / "ai-baseline-report.json"
DEFAULT_PGVECTOR_JSON = ROOT / "ai" / "eval" / "results" / "systems_pgvector_benchmark.json"
DEFAULT_CHART_OUT = ROOT / "docs" / "engineering" / "figures" / "systems_benchmark.png"
DEFAULT_INT8_MODEL = ROOT / "ai" / "eval" / ".cache" / "models" / "w600k_mbf_int8.onnx"
DEFAULT_LFW_ROOT = ROOT / "ai" / "eval" / "data" / "lfw" / "lfw"


def _percentile(values: list[float], pct: float) -> float:
    ordered = sorted(values)
    idx = min(len(ordered) - 1, max(0, round((pct / 100.0) * (len(ordered) - 1))))
    return round(ordered[idx], 2)


def _process_rss_mb() -> float:
    if os.name == "nt":
        class _PROCESS_MEMORY_COUNTERS(ctypes.Structure):
            _fields_ = [
                ("cb", ctypes.c_ulong),
                ("PageFaultCount", ctypes.c_ulong),
                ("PeakWorkingSetSize", ctypes.c_size_t),
                ("WorkingSetSize", ctypes.c_size_t),
                ("QuotaPeakPagedPoolUsage", ctypes.c_size_t),
                ("QuotaPagedPoolUsage", ctypes.c_size_t),
                ("QuotaPeakNonPagedPoolUsage", ctypes.c_size_t),
                ("QuotaNonPagedPoolUsage", ctypes.c_size_t),
                ("PagefileUsage", ctypes.c_size_t),
                ("PeakPagefileUsage", ctypes.c_size_t),
            ]

        counters = _PROCESS_MEMORY_COUNTERS()
        counters.cb = ctypes.sizeof(counters)
        handle = ctypes.windll.kernel32.GetCurrentProcess()
        if ctypes.windll.psapi.GetProcessMemoryInfo(handle, ctypes.byref(counters), counters.cb):
            return round(counters.WorkingSetSize / (1024 * 1024), 1)
    try:
        import resource

        rss = resource.getrusage(resource.RUSAGE_SELF).ru_maxrss
        return round((rss / 1024.0) if platform.system() != "Darwin" else (rss / (1024.0 * 1024.0)), 1)
    except Exception:
        return 0.0


def _load_real_face_bank(pipe: BiometricPipeline, max_faces: int = 24) -> tuple[list[np.ndarray], str]:
    bank: list[np.ndarray] = []
    if DEFAULT_LFW_ROOT.is_dir():
        for img_path in sorted(DEFAULT_LFW_ROOT.glob("*/*.jpg"))[:150]:
            img = cv2.imread(str(img_path))
            if img is None:
                continue
            try:
                pipe.verify_liveness_and_embed(img)
                bank.append(img)
                if len(bank) >= max_faces:
                    return bank, "lfw-real-faces"
            except Exception:
                continue

    fallback_candidates = [
        ROOT.parent / "IrisSample-IriAegis-26T" / "debug-admin-ref.jpg",
        ROOT.parent / "IrisSample-IriAegis-26T" / "debug-superadmin-ref.jpg",
    ]
    for cand in fallback_candidates:
        if cand.is_file():
            img = cv2.imread(str(cand))
            if img is not None:
                bank.append(img)
    if bank:
        return bank, "local-face-fixtures"
    raise RuntimeError("No real face images found for benchmark (expected ai/eval/data/lfw/lfw or fixture images)")


def _measure_stage_breakdown(pipe: BiometricPipeline, faces: list[np.ndarray], iterations: int) -> dict[str, dict[str, float]]:
    for img in faces[:3]:
        pipe.verify_liveness_and_embed(img)

    detect_ms: list[float] = []
    pad_ms: list[float] = []
    align_fqa_ms: list[float] = []
    embed_ms: list[float] = []
    total_ms: list[float] = []

    for i in range(iterations):
        img = faces[i % len(faces)]
        t0 = time.perf_counter()
        box, landmarks, pts_5 = pipe.detect_single_face_with_landmarks(img)
        t1 = time.perf_counter()
        pipe.predict_pad_multiscale(img, box)
        t2 = time.perf_counter()
        aligned = align_face_112(img, pts_5)
        assess_face_quality(img, aligned, landmarks, pts_5, mode="verify")
        t3 = time.perf_counter()
        pipe.extract_embedding_crop(aligned)
        t4 = time.perf_counter()

        detect_ms.append((t1 - t0) * 1000.0)
        pad_ms.append((t2 - t1) * 1000.0)
        align_fqa_ms.append((t3 - t2) * 1000.0)
        embed_ms.append((t4 - t3) * 1000.0)
        total_ms.append((t4 - t0) * 1000.0)

    def _stats(xs: list[float]) -> dict[str, float]:
        return {
            "mean": round(statistics.mean(xs), 2),
            "p50": _percentile(xs, 50),
            "p95": _percentile(xs, 95),
            "p99": _percentile(xs, 99),
        }

    return {
        "face_detect": _stats(detect_ms),
        "pad_multiscale_onnx": _stats(pad_ms),
        "align_and_fqa": _stats(align_fqa_ms),
        "embed_arcface_512d": _stats(embed_ms),
        "end_to_end_inference": _stats(total_ms),
    }


def _benchmark_concurrency(
    label: str,
    pool_size: int,
    embed_path: Path | None,
    faces: list[np.ndarray],
    concurrency_levels: list[int],
    requests_per_level: int = 32,
) -> dict[str, object]:
    prev_pool = os.environ.get("IRIAEGIS_LANDMARKER_POOL_SIZE")
    prev_model = os.environ.get("IRIAEGIS_EMBED_MODEL")
    try:
        os.environ["IRIAEGIS_LANDMARKER_POOL_SIZE"] = str(pool_size)
        if embed_path is not None:
            os.environ["IRIAEGIS_EMBED_MODEL"] = str(embed_path)
        else:
            os.environ.pop("IRIAEGIS_EMBED_MODEL", None)

        pipe = BiometricPipeline()
        for img in faces[: min(4, len(faces))]:
            pipe.verify_liveness_and_embed(img)

        stages = _measure_stage_breakdown(pipe, faces, iterations=24)
        rss_mb = _process_rss_mb()

        def _worker(idx: int) -> float:
            img = faces[idx % len(faces)]
            t0 = time.perf_counter()
            pipe.verify_liveness_and_embed(img)
            return (time.perf_counter() - t0) * 1000.0

        levels: list[dict[str, object]] = []
        for conc in concurrency_levels:
            n_req = max(requests_per_level, conc * 2)
            t_wall0 = time.perf_counter()
            with ThreadPoolExecutor(max_workers=conc) as pool:
                latencies = list(pool.map(_worker, range(n_req)))
            wall_sec = max(time.perf_counter() - t_wall0, 1e-6)
            levels.append(
                {
                    "concurrency": conc,
                    "requests": n_req,
                    "wall_sec": round(wall_sec, 3),
                    "rps": round(n_req / wall_sec, 2),
                    "mean_ms": round(statistics.mean(latencies), 2),
                    "p50_ms": _percentile(latencies, 50),
                    "p95_ms": _percentile(latencies, 95),
                    "p99_ms": _percentile(latencies, 99),
                }
            )

        return {
            "mode": label,
            "landmarker_pool_size": pool_size,
            "embed_model": str(pipe.embed_path.name),
            "rss_mb": rss_mb,
            "stages_single_thread_ms": stages,
            "concurrency_sweep": levels,
        }
    finally:
        if prev_pool is None:
            os.environ.pop("IRIAEGIS_LANDMARKER_POOL_SIZE", None)
        else:
            os.environ["IRIAEGIS_LANDMARKER_POOL_SIZE"] = prev_pool
        if prev_model is None:
            os.environ.pop("IRIAEGIS_EMBED_MODEL", None)
        else:
            os.environ["IRIAEGIS_EMBED_MODEL"] = prev_model


def plot_systems_chart(
    inference_report: dict[str, object],
    pgvector_path: Path = DEFAULT_PGVECTOR_JSON,
    out_chart: Path = DEFAULT_CHART_OUT,
) -> Path | None:
    if not pgvector_path.is_file():
        return None
    pg_data = json.loads(pgvector_path.read_text(encoding="utf-8"))
    scales_data = pg_data["scales"]

    fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(13.5, 5.2), dpi=160)

    # Panel 1: pgvector HNSW vs PG Exact vs NumPy Linear Scaling
    xs = [row["corpus_size"] for row in scales_data]
    x_pos = np.arange(len(xs))
    exact_p50 = [row["pg_exact_scan"]["p50_ms"] for row in scales_data]
    numpy_p50 = [row["numpy_linear"]["p50_ms"] for row in scales_data]
    hnsw64_p50 = [row["pg_hnsw"]["ef_search_64"]["p50_ms"] for row in scales_data]
    hnsw64_p95 = [row["pg_hnsw"]["ef_search_64"]["p95_ms"] for row in scales_data]
    recalls = [row["pg_hnsw"]["ef_search_64"]["recall_at_10"] for row in scales_data]

    ax1.plot(x_pos, exact_p50, marker="s", linewidth=2.2, color="#d97706", label="PG Exact Seq Scan (P50)")
    ax1.plot(x_pos, numpy_p50, marker="^", linewidth=2.0, linestyle="--", color="#64748b", label="In-memory NumPy Scan (P50)")
    ax1.plot(x_pos, hnsw64_p50, marker="o", linewidth=2.5, color="#0284c7", label="pgvector HNSW ef=64 (P50)")
    ax1.fill_between(x_pos, hnsw64_p50, hnsw64_p95, color="#0284c7", alpha=0.15, label="HNSW P50–P95 band")
    ax1.set_yscale("log")
    ax1.set_xticks(x_pos, [f"{n:,}" for n in xs])
    ax1.set_xlabel("Enrolled 512-D Vector Corpus Size (N)")
    ax1.set_ylabel("Query Latency (ms, log scale)")
    ax1.set_title("1:N Vector Search Scaling (pgvector 0.8.7 HNSW)")
    ax1.grid(True, which="both", linestyle=":", alpha=0.5)
    ax1.legend(loc="upper left", fontsize=8.5)
    for idx, (xp, yp, rec) in enumerate(zip(x_pos, hnsw64_p50, recalls)):
        ax1.annotate(
            f"{yp:.2f}ms\nR@10={rec:.3f}",
            xy=(xp, yp),
            xytext=(0, -24 if idx > 0 else 10),
            textcoords="offset points",
            ha="center",
            fontsize=8,
            color="#0369a1",
            fontweight="bold",
        )

    # Panel 2: Inference Concurrency RPS + P95
    modes = inference_report["modes"]
    colors = {
        "serialized_fp32": "#dc2626",
        "pooled_fp32": "#059669",
        "pooled_int8": "#2563eb",
    }
    labels = {
        "serialized_fp32": "Serialized Lock + FP32 (pool=1)",
        "pooled_fp32": "Pooled Landmarker + FP32 (pool=4)",
        "pooled_int8": "Pooled Landmarker + INT8 QDQ (pool=4)",
    }
    ax2_p95 = ax2.twinx()
    for mode_obj in modes:
        key = mode_obj["mode"]
        sweep = mode_obj["concurrency_sweep"]
        concs = [s["concurrency"] for s in sweep]
        rps_vals = [s["rps"] for s in sweep]
        p95_vals = [s["p95_ms"] for s in sweep]
        ax2.plot(concs, rps_vals, marker="o", linewidth=2.3, color=colors.get(key, "#111827"), label=labels.get(key, key))
        ax2_p95.plot(concs, p95_vals, marker="x", linewidth=1.4, linestyle=":", color=colors.get(key, "#111827"), alpha=0.65)

    ax2.set_xticks([1, 4, 8, 16])
    ax2.set_xlabel("Concurrent Requests (Threads)")
    ax2.set_ylabel("Throughput (Requests / sec)")
    ax2_p95.set_ylabel("Tail Latency P95 (ms, dotted)")
    ax2.set_title("End-to-End Pipeline Concurrency (Real Face Frames)")
    ax2.grid(True, linestyle=":", alpha=0.5)
    ax2.legend(loc="upper left", fontsize=8.5)

    fig.tight_layout()
    out_chart.parent.mkdir(parents=True, exist_ok=True)
    fig.savefig(out_chart)
    plt.close(fig)
    return out_chart


def run_benchmark(iterations: int = 30, requests_per_level: int = 32) -> dict[str, object]:
    probe_pipe = BiometricPipeline()
    faces, face_source = _load_real_face_bank(probe_pipe, max_faces=24)
    concurrency_levels = [1, 4, 8, 16]

    modes = [
        _benchmark_concurrency("serialized_fp32", pool_size=1, embed_path=None, faces=faces, concurrency_levels=concurrency_levels, requests_per_level=requests_per_level),
        _benchmark_concurrency("pooled_fp32", pool_size=4, embed_path=None, faces=faces, concurrency_levels=concurrency_levels, requests_per_level=requests_per_level),
    ]
    if DEFAULT_INT8_MODEL.is_file():
        modes.append(
            _benchmark_concurrency("pooled_int8", pool_size=4, embed_path=DEFAULT_INT8_MODEL, faces=faces, concurrency_levels=concurrency_levels, requests_per_level=requests_per_level)
        )

    # Keep docs/engineering/ai-baseline-report.json synced with pooled_fp32 real-face latencies
    pooled_fp32 = next(m for m in modes if m["mode"] == "pooled_fp32")
    baseline_report = {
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
            "landmarker_pool_size": 4,
            "hashes": probe_pipe.hashes,
        },
        "face_source": face_source,
        "iterations": 24,
        "latency_ms": pooled_fp32["stages_single_thread_ms"],
        "concurrency_sweep": pooled_fp32["concurrency_sweep"],
    }
    DEFAULT_BASELINE_OUT.parent.mkdir(parents=True, exist_ok=True)
    DEFAULT_BASELINE_OUT.write_text(json.dumps(baseline_report, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    systems_report = {
        "generated_at": baseline_report["generated_at"],
        "environment": baseline_report["environment"],
        "face_source": face_source,
        "face_bank_size": len(faces),
        "modes": modes,
    }
    DEFAULT_SYSTEMS_OUT.parent.mkdir(parents=True, exist_ok=True)
    DEFAULT_SYSTEMS_OUT.write_text(json.dumps(systems_report, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    chart = plot_systems_chart(systems_report)
    if chart is not None:
        systems_report["chart_path"] = str(chart)
    return systems_report


def main() -> int:
    parser = argparse.ArgumentParser(description="IriAegis Systems Concurrency & Latency Benchmark")
    parser.add_argument("--requests-per-level", type=int, default=32)
    args = parser.parse_args()
    result = run_benchmark(requests_per_level=args.requests_per_level)
    print(json.dumps(result, indent=2, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
