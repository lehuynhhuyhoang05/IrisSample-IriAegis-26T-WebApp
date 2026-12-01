from __future__ import annotations

import json
import random
from pathlib import Path
from typing import Any

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np

from ai.eval.download_lfw import EVAL_ROOT
from ai.eval.extract_lfw import NPZ_PATH
from ai.eval.metrics import evaluate_open_set_identification

RESULTS_DIR = EVAL_ROOT / "results"
FIGURES_DIR = EVAL_ROOT.parent.parent / "docs" / "engineering" / "figures"

MODELS: tuple[tuple[str, str, str, str], ...] = (
    ("emb_192_raw", "MobileFaceNet 192-D Raw", "#94a3b8", "--"),
    ("emb_192_aln", "MobileFaceNet 192-D + Umeyama", "#f59e0b", "-."),
    ("emb_sface", "OpenCV SFace 128-D (Apache-2.0)", "#0284c7", ":"),
    ("emb_arcface", "ArcFace w600k_mbf 512-D", "#0d7a6b", "-"),
)
GALLERY_SIZES: tuple[int, ...] = (10, 50, 100, 250, 500)


def _plot_identification(summary_by_model: dict[str, list[dict[str, Any]]]) -> None:
    FIGURES_DIR.mkdir(parents=True, exist_ok=True)
    fig, axes = plt.subplots(1, 2, figsize=(11.0, 4.4), dpi=180)

    for key, label, color, ls in MODELS:
        rows = summary_by_model[key]
        ns = [r["gallery_size"] for r in rows]
        rank1 = [r["rank1_mean"] * 100.0 for r in rows]
        fnir = [r["fnir_at_fpir_mean"] * 100.0 for r in rows]
        axes[0].plot(ns, rank1, marker="o", color=color, linestyle=ls, linewidth=2.0 if key == "emb_arcface" else 1.6, label=label)
        axes[1].plot(ns, fnir, marker="o", color=color, linestyle=ls, linewidth=2.0 if key == "emb_arcface" else 1.6, label=label)

    axes[0].set_title("Closed-Set Rank-1 Identification vs Gallery Size N")
    axes[0].set_xlabel("Enrolled Gallery Size (N subjects)")
    axes[0].set_ylabel("Rank-1 Accuracy (%)")
    axes[0].set_ylim(0, 102)
    axes[0].grid(True, alpha=0.25)
    axes[0].legend(loc="lower left", fontsize=8)

    axes[1].set_title("Open-Set FNIR @ FPIR = 1% vs Gallery Size N (Lower is Better)")
    axes[1].set_xlabel("Enrolled Gallery Size (N subjects)")
    axes[1].set_ylabel("FNIR @ FPIR = 1% (%)")
    axes[1].set_ylim(-2, 102)
    axes[1].grid(True, alpha=0.25)
    axes[1].legend(loc="upper left", fontsize=8)

    fig.suptitle("LFW 1:N Kiosk Identification Scaling (Mated + Non-Mated Probes)", fontsize=11)
    fig.tight_layout()
    fig.savefig(FIGURES_DIR / "identification_cmc_fpir_lfw.png", dpi=180)
    plt.close(fig)


def run_identification_benchmark(n_trials: int = 5, seed: int = 42) -> dict[str, Any]:
    if not NPZ_PATH.is_file():
        raise FileNotFoundError(f"Cache missing at {NPZ_PATH}; run ai.eval.extract_lfw first")

    cache = np.load(NPZ_PATH, allow_pickle=False)
    valid_mask = cache["valid_mask"].astype(bool)
    person_ids = cache["person_ids"]

    by_person: dict[str, list[int]] = {}
    for idx, ok in enumerate(valid_mask):
        if ok:
            by_person.setdefault(str(person_ids[idx]), []).append(idx)

    multi_persons = sorted(pid for pid, idxs in by_person.items() if len(idxs) >= 2)
    single_persons = sorted(pid for pid, idxs in by_person.items() if len(idxs) == 1)
    if len(multi_persons) < max(GALLERY_SIZES):
        raise ValueError(f"Expected >= {max(GALLERY_SIZES)} multi-image subjects, got {len(multi_persons)}")

    rng = random.Random(seed)
    nonmated_pool = single_persons[:500]
    nonmated_indices = [by_person[pid][0] for pid in nonmated_pool]

    # Pre-generate deterministic trial splits shared across all 4 models so comparison is apples-to-apples.
    trials_by_n: dict[int, list[tuple[list[int], list[str], list[int], list[str]]]] = {}
    for n in GALLERY_SIZES:
        trial_list = []
        for _ in range(n_trials):
            enrolled = rng.sample(multi_persons, n)
            gal_idx: list[int] = []
            gal_ids: list[str] = []
            probe_idx: list[int] = []
            probe_ids: list[str] = []
            for pid in enrolled:
                imgs = list(by_person[pid])
                rng.shuffle(imgs)
                gal_idx.append(imgs[0])
                gal_ids.append(pid)
                for extra in imgs[1:]:
                    probe_idx.append(extra)
                    probe_ids.append(pid)
            for nm_pid, nm_i in zip(nonmated_pool, nonmated_indices):
                probe_idx.append(nm_i)
                probe_ids.append(nm_pid)
            trial_list.append((gal_idx, gal_ids, probe_idx, probe_ids))
        trials_by_n[n] = trial_list

    summary_by_model: dict[str, list[dict[str, Any]]] = {}
    for key, label, _, _ in MODELS:
        embs = cache[key]
        rows: list[dict[str, Any]] = []
        for n in GALLERY_SIZES:
            per_trial = [
                evaluate_open_set_identification(embs[g_idx], g_ids, embs[p_idx], p_ids, target_fpir=0.01)
                for g_idx, g_ids, p_idx, p_ids in trials_by_n[n]
            ]
            rows.append(
                {
                    "model": key,
                    "label": label,
                    "gallery_size": n,
                    "n_trials": n_trials,
                    "mated_probes_avg": round(float(np.mean([t["n_mated_probes"] for t in per_trial])), 1),
                    "nonmated_probes": per_trial[0]["n_nonmated_probes"],
                    "rank1_mean": round(float(np.mean([t["rank1"] for t in per_trial])), 6),
                    "rank1_std": round(float(np.std([t["rank1"] for t in per_trial])), 6),
                    "rank5_mean": round(float(np.mean([t["rank5"] for t in per_trial])), 6),
                    "fnir_at_fpir_mean": round(float(np.mean([t["fnir_at_fpir"] for t in per_trial])), 6),
                    "fnir_at_fpir_std": round(float(np.std([t["fnir_at_fpir"] for t in per_trial])), 6),
                    "margin_p10_mean": round(float(np.mean([t["margin_p10"] for t in per_trial if t["margin_p10"] is not None])), 6),
                    "margin_p50_mean": round(float(np.mean([t["margin_p50"] for t in per_trial if t["margin_p50"] is not None])), 6),
                }
            )
        summary_by_model[key] = rows

    _plot_identification(summary_by_model)
    RESULTS_DIR.mkdir(parents=True, exist_ok=True)
    out_path = RESULTS_DIR / "track_a_identification.json"
    payload = {
        "benchmark": "LFW Open-Set 1:N Identification",
        "multi_image_subjects_available": len(multi_persons),
        "nonmated_distractors": len(nonmated_pool),
        "gallery_sizes": list(GALLERY_SIZES),
        "results_by_model": summary_by_model,
    }
    out_path.write_text(json.dumps(payload, indent=2), encoding="utf-8")
    print(f"[done] wrote {out_path}")
    return payload


def main() -> None:
    out = run_identification_benchmark()
    for key, rows in out["results_by_model"].items():
        r10 = rows[0]
        r500 = rows[-1]
        print(
            f"  {key:14s} | N=10 Rank1={r10['rank1_mean']*100:.1f}% FNIR@1%={r10['fnir_at_fpir_mean']*100:.1f}% | "
            f"N=500 Rank1={r500['rank1_mean']*100:.1f}% FNIR@1%={r500['fnir_at_fpir_mean']*100:.1f}% "
            f"(margin p50={r500['margin_p50_mean']:.3f})"
        )


if __name__ == "__main__":
    main()
