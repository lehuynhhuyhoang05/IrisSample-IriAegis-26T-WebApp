from __future__ import annotations

import argparse
import json
from pathlib import Path
from typing import Any

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np

from ai.calibration import _DEFAULT_CALIBRATION_PATH, load_calibration_profiles
from ai.eval.dataset import PairRecord, load_lfw_official_pairs
from ai.eval.download_lfw import DATA_DIR, EVAL_ROOT, resolve_lfw_images_root
from ai.eval.extract_lfw import META_PATH, NPZ_PATH
from ai.eval.metrics import (
    apply_platt,
    compute_brier,
    compute_ece,
    compute_roc_det,
    compute_verification_summary,
    fit_platt_scaling,
    reliability_bins,
    shift_platt_to_threshold,
    tar_at_far,
)

RESULTS_DIR = EVAL_ROOT / "results"
FIGURES_DIR = EVAL_ROOT.parent.parent / "docs" / "engineering" / "figures"

MODELS: tuple[tuple[str, str, str, str], ...] = (
    ("emb_192_raw", "MobileFaceNet 192-D Raw (Baseline)", "#94a3b8", "--"),
    ("emb_192_aln", "MobileFaceNet 192-D + 5-pt Umeyama", "#f59e0b", "-."),
    ("emb_sface", "OpenCV SFace 128-D (Apache-2.0)", "#0284c7", ":"),
    ("emb_arcface", "ArcFace w600k_mbf 512-D + 5-pt Umeyama", "#0d7a6b", "-"),
)


def _score_pairs(
    pairs: list[PairRecord],
    lfw_root: Path,
    rel_to_idx: dict[str, int],
    valid_mask: np.ndarray,
    embeddings: np.ndarray,
) -> tuple[np.ndarray, np.ndarray, np.ndarray, int]:
    scores: list[float] = []
    labels: list[bool] = []
    folds: list[int] = []
    dropped = 0
    for pair in pairs:
        rel_a = pair.path_a.relative_to(lfw_root).as_posix()
        rel_b = pair.path_b.relative_to(lfw_root).as_posix()
        ia = rel_to_idx.get(rel_a)
        ib = rel_to_idx.get(rel_b)
        if ia is None or ib is None or not valid_mask[ia] or not valid_mask[ib]:
            dropped += 1
            continue
        scores.append(float(np.dot(embeddings[ia], embeddings[ib])))
        labels.append(pair.is_same)
        folds.append(pair.fold_id)
    return (
        np.asarray(scores, dtype=np.float64),
        np.asarray(labels, dtype=bool),
        np.asarray(folds, dtype=np.int32),
        dropped,
    )


def _ten_fold_cv_accuracy(scores: np.ndarray, labels: np.ndarray, folds: np.ndarray) -> dict[str, Any]:
    accs: list[float] = []
    taus: list[float] = []
    for hold in sorted(np.unique(folds)):
        train = folds != hold
        test = folds == hold
        tr_s, tr_y = scores[train], labels[train]
        te_s, te_y = scores[test], labels[test]
        cands = np.linspace(float(tr_s.min()) - 0.01, float(tr_s.max()) + 0.01, 400)
        best_tau = float(cands[0])
        best_acc = -1.0
        for tau in cands:
            acc = float(np.mean((tr_s >= tau) == tr_y))
            if acc > best_acc:
                best_acc = acc
                best_tau = float(tau)
        test_acc = float(np.mean((te_s >= best_tau) == te_y))
        accs.append(test_acc)
        taus.append(best_tau)
    return {
        "mean_acc": round(float(np.mean(accs)), 6),
        "std_acc": round(float(np.std(accs)), 6),
        "mean_cv_threshold": round(float(np.mean(taus)), 6),
    }


def _plot_roc_and_det(curves: dict[str, dict[str, Any]], summaries: dict[str, dict[str, Any]]) -> None:
    FIGURES_DIR.mkdir(parents=True, exist_ok=True)

    # 1. ROC curve (log FAR x-axis for biometric operating region 1e-4..1)
    fig, ax = plt.subplots(figsize=(7.6, 5.2), dpi=180)
    for key, label, color, ls in MODELS:
        c = curves[key]
        s = summaries[key]
        fpr = np.clip(c["fpr"], 1e-4, 1.0)
        ax.plot(
            fpr,
            c["tpr"] * 100.0,
            color=color,
            linestyle=ls,
            linewidth=2.2 if key == "emb_arcface" else 1.7,
            label=f"{label} (AUC={s['auc_roc']:.4f}, TAR@1e-3={s['tar_at_far_1e-3']*100:.1f}%)",
        )
    ax.axvline(1e-3, color="#64748b", linestyle=":", linewidth=1.1, label="FAR = 1e-3 target")
    ax.set_xscale("log")
    ax.set_xlim(1e-4, 1.0)
    ax.set_ylim(0, 101)
    ax.set_xlabel("False Accept Rate (FAR, log scale)")
    ax.set_ylabel("True Accept Rate (TAR, %)")
    ax.set_title("LFW 6,000-Pair 1:1 Verification — ROC Curves")
    ax.grid(True, which="both", alpha=0.25)
    ax.legend(loc="lower right", fontsize=8)
    fig.tight_layout()
    fig.savefig(FIGURES_DIR / "roc_verification_lfw.png", dpi=180)
    plt.close(fig)

    # 2. DET curve (FAR vs FRR)
    fig, ax = plt.subplots(figsize=(7.2, 5.2), dpi=180)
    for key, label, color, ls in MODELS:
        c = curves[key]
        s = summaries[key]
        fpr = np.clip(c["fpr"] * 100.0, 0.01, 100.0)
        fnr = np.clip(c["fnr"] * 100.0, 0.01, 100.0)
        ax.plot(
            fpr,
            fnr,
            color=color,
            linestyle=ls,
            linewidth=2.2 if key == "emb_arcface" else 1.7,
            label=f"{label} (EER={s['eer']*100:.2f}%)",
        )
    ax.plot([0.05, 50], [0.05, 50], color="#cbd5e1", linestyle="--", linewidth=1.0, label="EER diagonal")
    ax.set_xscale("log")
    ax.set_yscale("log")
    ax.set_xlim(0.05, 60)
    ax.set_ylim(0.05, 60)
    ax.set_xlabel("False Accept Rate — FAR (%, log scale)")
    ax.set_ylabel("False Reject Rate — FRR (%, log scale)")
    ax.set_title("LFW 6,000-Pair 1:1 Verification — DET Curves (Lower is Better)")
    ax.grid(True, which="both", alpha=0.25)
    ax.legend(loc="upper right", fontsize=8)
    fig.tight_layout()
    fig.savefig(FIGURES_DIR / "det_verification_lfw.png", dpi=180)
    plt.close(fig)


def _plot_score_distributions(
    raw_scores_map: dict[str, tuple[np.ndarray, np.ndarray]],
    summaries: dict[str, dict[str, Any]],
) -> None:
    fig, axes = plt.subplots(1, 2, figsize=(11.0, 4.4), dpi=180, sharey=True)
    panels = (
        ("emb_192_raw", "Baseline: MobileFaceNet 192-D Raw", 0.75, axes[0]),
        ("emb_arcface", "Upgraded: ArcFace w600k_mbf 512-D + Umeyama", 0.40, axes[1]),
    )
    bins = np.linspace(-0.35, 1.05, 56)
    for key, title, op_tau, ax in panels:
        s, y = raw_scores_map[key]
        meta = summaries[key]
        ax.hist(s[~y], bins=bins, density=True, alpha=0.55, color="#e11d48", label=f"Impostor (μ={meta['impostor_mean']:.3f})")
        ax.hist(s[y], bins=bins, density=True, alpha=0.55, color="#0d7a6b", label=f"Genuine (μ={meta['genuine_mean']:.3f})")
        ax.axvline(op_tau, color="#0f172a", linestyle="--", linewidth=1.5, label=f"Threshold={op_tau:.2f}")
        ax.set_title(f"{title}\nd'={meta['d_prime']:.2f}, EER={meta['eer']*100:.2f}%", fontsize=9.5)
        ax.set_xlabel("Cosine Similarity")
        ax.grid(True, alpha=0.25)
        ax.legend(fontsize=8)
    axes[0].set_ylabel("Probability Density")
    fig.suptitle("Genuine vs Impostor Cosine Distributions on LFW (6,000 Pairs)", fontsize=11)
    fig.tight_layout()
    fig.savefig(FIGURES_DIR / "score_distributions_lfw.png", dpi=180)
    plt.close(fig)


def _plot_platt_reliability(
    test_scores: np.ndarray,
    test_labels: np.ndarray,
    platt_a: float,
    platt_b: float,
    ece_before: float,
    ece_after: float,
) -> None:
    raw_probs = np.clip(test_scores, 0.0, 1.0)
    cal_probs = apply_platt(test_scores, platt_a, platt_b)
    bins_raw = reliability_bins(raw_probs, test_labels, n_bins=10)
    bins_cal = reliability_bins(cal_probs, test_labels, n_bins=10)

    fig, ax = plt.subplots(figsize=(6.4, 5.2), dpi=180)
    ax.plot([0, 1], [0, 1], linestyle="--", color="#94a3b8", label="Perfect Calibration")
    ax.plot(
        bins_raw["mean_predicted"],
        bins_raw["fraction_positive"],
        marker="s",
        color="#f59e0b",
        linewidth=1.8,
        label=f"Raw Clipped Cosine (ECE={ece_before:.3f})",
    )
    ax.plot(
        bins_cal["mean_predicted"],
        bins_cal["fraction_positive"],
        marker="o",
        color="#0d7a6b",
        linewidth=2.2,
        label=f"Platt Calibrated (ECE={ece_after:.3f})",
    )
    ax.set_xlim(0, 1)
    ax.set_ylim(0, 1.02)
    ax.set_xlabel("Mean Predicted Confidence")
    ax.set_ylabel("Empirical Match Fraction (DevTest)")
    ax.set_title("Reliability Diagram on Held-Out LFW DevTest (1,000 Pairs)")
    ax.grid(True, alpha=0.25)
    ax.legend(loc="upper left", fontsize=8.5)
    fig.tight_layout()
    fig.savefig(FIGURES_DIR / "platt_reliability_lfw.png", dpi=180)
    plt.close(fig)


def run_verification_benchmark(write_calibration: bool = False) -> dict[str, Any]:
    if not NPZ_PATH.is_file():
        raise FileNotFoundError(f"Cache missing at {NPZ_PATH}; run ai.eval.extract_lfw first")

    lfw_root = resolve_lfw_images_root(DATA_DIR)
    cache = np.load(NPZ_PATH, allow_pickle=False)
    rel_paths = [str(p) for p in cache["rel_paths"]]
    rel_to_idx = {rel: idx for idx, rel in enumerate(rel_paths)}
    valid_mask = cache["valid_mask"].astype(bool)
    extract_meta = json.loads(META_PATH.read_text(encoding="utf-8"))

    # 1. Official 6,000-pair 10-fold LFW Verification
    official_pairs = load_lfw_official_pairs(lfw_root, DATA_DIR / "pairs.txt")
    curves: dict[str, dict[str, Any]] = {}
    summaries: dict[str, dict[str, Any]] = {}
    raw_scores_map: dict[str, tuple[np.ndarray, np.ndarray]] = {}

    for key, label, _, _ in MODELS:
        embs = cache[key]
        s, y, folds, dropped = _score_pairs(official_pairs, lfw_root, rel_to_idx, valid_mask, embs)
        curves[key] = compute_roc_det(s, y)
        summary = compute_verification_summary(s, y, groups=folds, n_boot=1000, seed=42)
        summary["label"] = label
        summary["dropped_pairs_fta"] = dropped
        summary["cv_10fold"] = _ten_fold_cv_accuracy(s, y, folds)
        summaries[key] = summary
        raw_scores_map[key] = (s, y)

    # 2. Strict DevTrain (Cal) -> DevTest (Held-Out Test) for threshold locking & Platt fit
    cal_pairs = load_lfw_official_pairs(lfw_root, DATA_DIR / "pairsDevTrain.txt")
    test_pairs = load_lfw_official_pairs(lfw_root, DATA_DIR / "pairsDevTest.txt")

    arc_embs = cache["emb_arcface"]
    s_cal, y_cal, _, drop_cal = _score_pairs(cal_pairs, lfw_root, rel_to_idx, valid_mask, arc_embs)
    s_test, y_test, _, drop_test = _score_pairs(test_pairs, lfw_root, rel_to_idx, valid_mask, arc_embs)

    _, tau_cal_far1e3 = tar_at_far(s_cal, y_cal, 1e-3)
    cal_curve = compute_roc_det(s_cal, y_cal)
    tau_cal_eer = float(cal_curve["eer_threshold"])

    # Evaluate locked thresholds untouched on held-out DevTest
    locked_eval: dict[str, Any] = {}
    for name, tau in (("devtrain_far_1e-3", tau_cal_far1e3), ("devtrain_eer", tau_cal_eer), ("prod_default_0.40", 0.40)):
        far_te = float(np.mean(s_test[~y_test] >= tau))
        tar_te = float(np.mean(s_test[y_test] >= tau))
        locked_eval[name] = {
            "threshold": round(tau, 6),
            "test_far": round(far_te, 6),
            "test_tar": round(tar_te, 6),
        }

    # Fit Platt logistic parameters strictly on DevTrain, measure ECE/Brier on DevTest
    platt_a, platt_b_raw = fit_platt_scaling(s_cal, y_cal)
    raw_test_probs = np.clip(s_test, 0.0, 1.0)
    cal_test_probs = apply_platt(s_test, platt_a, platt_b_raw)
    ece_before = compute_ece(raw_test_probs, y_test)
    ece_after = compute_ece(cal_test_probs, y_test)
    brier_before = compute_brier(raw_test_probs, y_test)
    brier_after = compute_brier(cal_test_probs, y_test)

    # Deployment intercept centers posterior 0.50 at production operating threshold (max(0.40, tau_far_1e-3))
    op_threshold = round(max(0.40, tau_cal_far1e3), 4)
    platt_b_deploy = shift_platt_to_threshold(platt_a, op_threshold)

    _plot_roc_and_det(curves, summaries)
    _plot_score_distributions(raw_scores_map, summaries)
    _plot_platt_reliability(s_test, y_test, platt_a, platt_b_raw, ece_before, ece_after)

    calibration_block = {
        "fitted_on": "LFW pairsDevTrain.txt (subject-disjoint from pairsDevTest.txt)",
        "n_cal_pairs": int(s_cal.size),
        "n_test_pairs": int(s_test.size),
        "dropped_cal": drop_cal,
        "dropped_test": drop_test,
        "platt_a": round(platt_a, 4),
        "platt_b_raw": round(platt_b_raw, 4),
        "operating_threshold": op_threshold,
        "platt_b_deploy": round(platt_b_deploy, 4),
        "test_ece_raw_cosine": round(ece_before, 6),
        "test_ece_platt": round(ece_after, 6),
        "test_brier_raw_cosine": round(brier_before, 6),
        "test_brier_platt": round(brier_after, 6),
        "locked_threshold_eval_on_devtest": locked_eval,
    }

    if write_calibration:
        existing = load_calibration_profiles(_DEFAULT_CALIBRATION_PATH)
        payload = {
            "arcface-w600k-mbf-512d": {
                "a": round(platt_a, 4),
                "b": round(platt_b_deploy, 4),
                "raw_b": round(platt_b_raw, 4),
                "operating_threshold": op_threshold,
                "calibration_split": "LFW pairsDevTrain (n=2200) evaluated on pairsDevTest (n=1000)",
                "ece_before": round(ece_before, 6),
                "ece_after": round(ece_after, 6),
                "brier_before": round(brier_before, 6),
                "brier_after": round(brier_after, 6),
                "model_sha256": extract_meta["model_hashes"]["arcface_w600k_mbf_sha256"],
            },
            "mobilefacenet-192d-v1": {
                "a": existing["mobilefacenet-192d-v1"][0],
                "b": existing["mobilefacenet-192d-v1"][1],
                "operating_threshold": 0.75,
                "note": "Legacy baseline profile kept for backward compatibility",
            },
        }
        _DEFAULT_CALIBRATION_PATH.write_text(json.dumps(payload, indent=2), encoding="utf-8")
        print(f"[calibration] updated {_DEFAULT_CALIBRATION_PATH}")

    RESULTS_DIR.mkdir(parents=True, exist_ok=True)
    report = {
        "benchmark": "LFW Official 1:1 Verification (pairs.txt) + DevTrain->DevTest Calibration",
        "extract_meta": extract_meta,
        "lfw_10fold_verification": summaries,
        "devtrain_to_devtest_calibration": calibration_block,
    }
    out_path = RESULTS_DIR / "track_a_verification.json"
    out_path.write_text(json.dumps(report, indent=2), encoding="utf-8")
    print(f"[done] wrote {out_path}")
    return report


def main() -> None:
    parser = argparse.ArgumentParser(description="Run Track A LFW 1:1 verification and Platt calibration.")
    parser.add_argument("--write-calibration", action="store_true", help="Write fitted Platt params to ai/models/calibration.json")
    args = parser.parse_args()
    out = run_verification_benchmark(write_calibration=args.write_calibration)
    for k, s in out["lfw_10fold_verification"].items():
        print(
            f"  {k:14s} | AUC={s['auc_roc']:.4f} | PR-AUC={s['pr_auc']:.4f} | "
            f"EER={s['eer']*100:.2f}% | TAR@1e-3={s['tar_at_far_1e-3']*100:.1f}% | "
            f"10F-Acc={s['cv_10fold']['mean_acc']*100:.2f}±{s['cv_10fold']['std_acc']*100:.2f}%"
        )
    cal = out["devtrain_to_devtest_calibration"]
    print(
        f"  Platt DevTrain->DevTest: a={cal['platt_a']}, b_raw={cal['platt_b_raw']}, "
        f"b_deploy={cal['platt_b_deploy']} (tau={cal['operating_threshold']}), "
        f"ECE {cal['test_ece_raw_cosine']:.4f} -> {cal['test_ece_platt']:.4f}, "
        f"Brier {cal['test_brier_raw_cosine']:.4f} -> {cal['test_brier_platt']:.4f}"
    )


if __name__ == "__main__":
    main()
