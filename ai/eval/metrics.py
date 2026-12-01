from __future__ import annotations

import math
from typing import Any, Callable

import numpy as np


def _as_1d_float(values: Any) -> np.ndarray:
    arr = np.asarray(values, dtype=np.float64).ravel()
    if arr.size == 0:
        raise ValueError("Input array must not be empty")
    return arr


def _as_1d_bool(values: Any) -> np.ndarray:
    arr = np.asarray(values, dtype=bool).ravel()
    if arr.size == 0:
        raise ValueError("Label array must not be empty")
    return arr


def compute_roc_det(scores: Any, labels: Any) -> dict[str, Any]:
    """Computes exact tie-aware ROC, DET, AUC-ROC, PR-AUC, and Equal Error Rate (EER)."""
    s = _as_1d_float(scores)
    y = _as_1d_bool(labels)
    if s.size != y.size:
        raise ValueError(f"scores ({s.size}) and labels ({y.size}) length mismatch")

    n_pos = int(y.sum())
    n_neg = int((~y).sum())
    if n_pos == 0 or n_neg == 0:
        raise ValueError("Both positive and negative samples are required for ROC/DET")

    order = np.argsort(-s, kind="mergesort")
    s_sorted = s[order]
    y_sorted = y[order]

    # Group tied scores so ROC/PR does not depend on tie ordering.
    distinct_idx = np.where(np.diff(s_sorted) != 0)[0]
    threshold_idx = np.r_[distinct_idx, s_sorted.size - 1]

    tps = np.cumsum(y_sorted)[threshold_idx].astype(np.float64)
    fps = (threshold_idx + 1 - tps).astype(np.float64)

    tpr = np.r_[0.0, tps / n_pos]
    fpr = np.r_[0.0, fps / n_neg]
    fnr = 1.0 - tpr
    thresholds = np.r_[float(s_sorted[0]) + 1e-6, s_sorted[threshold_idx]]

    auc_roc = float(np.trapezoid(tpr, fpr))

    # Average precision (step-wise PR-AUC matching sklearn average_precision_score)
    precision = tps / (tps + fps)
    recall = tps / n_pos
    prev_recall = np.r_[0.0, recall[:-1]]
    pr_auc = float(np.sum((recall - prev_recall) * precision))

    # Linear interpolation of EER where (FPR - FNR) crosses 0.
    diff = fpr - fnr
    eer = 0.0
    eer_thresh = float(thresholds[-1])
    cross = np.where(diff >= 0.0)[0]
    if cross.size > 0:
        idx = int(cross[0])
        if idx == 0:
            eer = float(0.5 * (fpr[0] + fnr[0]))
            eer_thresh = float(thresholds[0])
        else:
            d0, d1 = diff[idx - 1], diff[idx]
            alpha = 0.0 if d1 == d0 else float(-d0 / (d1 - d0))
            eer = float(fpr[idx - 1] + alpha * (fpr[idx] - fpr[idx - 1]))
            eer_thresh = float(thresholds[idx - 1] + alpha * (thresholds[idx] - thresholds[idx - 1]))

    return {
        "thresholds": thresholds,
        "fpr": fpr,
        "tpr": tpr,
        "fnr": fnr,
        "auc_roc": auc_roc,
        "pr_auc": pr_auc,
        "eer": max(0.0, min(1.0, eer)),
        "eer_threshold": eer_thresh,
    }


def tar_at_far(scores: Any, labels: Any, target_far: float, curve: dict[str, Any] | None = None) -> tuple[float, float]:
    """Returns highest TAR (TPR) whose empirical FAR (FPR) does not exceed target_far, plus threshold tau."""
    roc = curve if curve is not None else compute_roc_det(scores, labels)
    fpr = roc["fpr"]
    tpr = roc["tpr"]
    thresholds = roc["thresholds"]
    valid = np.where(fpr <= target_far + 1e-12)[0]
    if valid.size == 0:
        return 0.0, float(thresholds[0])
    idx = int(valid[-1])
    return float(tpr[idx]), float(thresholds[idx])


def bootstrap_metric_ci(
    metric_fn: Callable[[np.ndarray], float],
    n_items: int,
    groups: Any | None = None,
    n_boot: int = 1000,
    seed: int = 42,
    alpha: float = 0.05,
) -> tuple[float, float]:
    """Computes percentile bootstrap confidence interval, optionally clustered by group ID."""
    rng = np.random.default_rng(seed)
    vals: list[float] = []

    if groups is None:
        for _ in range(n_boot):
            idx = rng.integers(0, n_items, size=n_items)
            try:
                v = float(metric_fn(idx))
                if math.isfinite(v):
                    vals.append(v)
            except ValueError:
                continue
    else:
        g_arr = np.asarray(list(groups))
        if g_arr.size != n_items:
            raise ValueError("groups length must match n_items")
        unique_groups = np.unique(g_arr)
        cluster_indices = [np.where(g_arr == g)[0] for g in unique_groups]
        n_clusters = len(cluster_indices)
        for _ in range(n_boot):
            picked = rng.integers(0, n_clusters, size=n_clusters)
            idx = np.concatenate([cluster_indices[c] for c in picked])
            try:
                v = float(metric_fn(idx))
                if math.isfinite(v):
                    vals.append(v)
            except ValueError:
                continue

    if not vals:
        return float("nan"), float("nan")
    lo = float(np.percentile(vals, 100.0 * (alpha / 2.0)))
    hi = float(np.percentile(vals, 100.0 * (1.0 - alpha / 2.0)))
    return lo, hi


def compute_verification_summary(
    scores: Any,
    labels: Any,
    groups: Any | None = None,
    n_boot: int = 1000,
    seed: int = 42,
) -> dict[str, Any]:
    """Computes full 1:1 biometric verification summary with EER, PR-AUC, TAR@FAR, d', and 95% CIs."""
    s = _as_1d_float(scores)
    y = _as_1d_bool(labels)
    curve = compute_roc_det(s, y)

    tar_1e2, tau_1e2 = tar_at_far(s, y, 1e-2, curve=curve)
    tar_1e3, tau_1e3 = tar_at_far(s, y, 1e-3, curve=curve)
    tar_1e4, tau_1e4 = tar_at_far(s, y, 1e-4, curve=curve)

    gen = s[y]
    imp = s[~y]
    mu_g, sd_g = float(np.mean(gen)), float(np.std(gen))
    mu_i, sd_i = float(np.mean(imp)), float(np.std(imp))
    denom = math.sqrt(0.5 * (sd_g * sd_g + sd_i * sd_i))
    d_prime = (mu_g - mu_i) / denom if denom > 1e-12 else 0.0

    eer_ci = bootstrap_metric_ci(
        lambda idx: float(compute_roc_det(s[idx], y[idx])["eer"]),
        s.size,
        groups=groups,
        n_boot=n_boot,
        seed=seed,
    )
    tar_ci = bootstrap_metric_ci(
        lambda idx: float(tar_at_far(s[idx], y[idx], 1e-3)[0]),
        s.size,
        groups=groups,
        n_boot=n_boot,
        seed=seed + 1,
    )

    return {
        "n_pairs": int(s.size),
        "n_genuine": int(y.sum()),
        "n_impostor": int((~y).sum()),
        "auc_roc": round(curve["auc_roc"], 6),
        "pr_auc": round(curve["pr_auc"], 6),
        "eer": round(curve["eer"], 6),
        "eer_ci95": [round(eer_ci[0], 6), round(eer_ci[1], 6)],
        "eer_threshold": round(curve["eer_threshold"], 6),
        "tar_at_far_1e-2": round(tar_1e2, 6),
        "tau_far_1e-2": round(tau_1e2, 6),
        "tar_at_far_1e-3": round(tar_1e3, 6),
        "tar_at_far_1e-3_ci95": [round(tar_ci[0], 6), round(tar_ci[1], 6)],
        "tau_far_1e-3": round(tau_1e3, 6),
        "tar_at_far_1e-4": round(tar_1e4, 6),
        "tau_far_1e-4": round(tau_1e4, 6),
        "genuine_mean": round(mu_g, 6),
        "genuine_std": round(sd_g, 6),
        "impostor_mean": round(mu_i, 6),
        "impostor_std": round(sd_i, 6),
        "d_prime": round(d_prime, 4),
    }


def fit_platt_scaling(
    scores: Any,
    labels: Any,
    l2_reg: float = 1e-4,
    max_iter: int = 100,
) -> tuple[float, float]:
    """Fits logistic calibration P(y=1|s) = sigmoid(a*s + b) via damped Newton-Raphson (Lin et al., 2007)."""
    s = _as_1d_float(scores)
    y = _as_1d_bool(labels)
    n_pos = float(y.sum())
    n_neg = float((~y).sum())
    if n_pos == 0 or n_neg == 0:
        raise ValueError("Both classes required to fit Platt scaling")

    t_pos = (n_pos + 1.0) / (n_pos + 2.0)
    t_neg = 1.0 / (n_neg + 2.0)
    targets = np.where(y, t_pos, t_neg)

    a = 0.0
    b = math.log((n_neg + 1.0) / (n_pos + 1.0))
    sigma = 1e-12

    def _loss(param_a: float, param_b: float) -> float:
        f = np.clip(param_a * s + param_b, -40.0, 40.0)
        nll = np.sum(np.logaddexp(0.0, f) - targets * f)
        return float(nll + 0.5 * l2_reg * (param_a * param_a))

    current_loss = _loss(a, b)
    for _ in range(max_iter):
        f = np.clip(a * s + b, -40.0, 40.0)
        p = np.where(f >= 0.0, 1.0 / (1.0 + np.exp(-f)), np.exp(f) / (1.0 + np.exp(f)))
        w = p * (1.0 - p)
        g = p - targets  # d(loss)/df because p = sigmoid(a*s + b)

        # Wait: NLL = sum( -t*log(p) - (1-t)*log(1-p) ), so d(NLL)/df = p - t
        g_a = float(np.dot(g, s) + l2_reg * a)
        g_b = float(np.sum(g))
        h_aa = float(np.dot(w, s * s) + l2_reg + sigma)
        h_bb = float(np.sum(w) + sigma)
        h_ab = float(np.dot(w, s))

        det = h_aa * h_bb - h_ab * h_ab
        if abs(det) < 1e-18:
            break
        step_a = -(h_bb * g_a - h_ab * g_b) / det
        step_b = -(-h_ab * g_a + h_aa * g_b) / det
        gd = g_a * step_a + g_b * step_b

        step_size = 1.0
        while step_size >= 1e-10:
            na = a + step_size * step_a
            nb = b + step_size * step_b
            new_loss = _loss(na, nb)
            if new_loss <= current_loss + 1e-4 * step_size * gd:
                a, b, current_loss = na, nb, new_loss
                break
            step_size *= 0.5

        if abs(g_a) < 1e-6 and abs(g_b) < 1e-6:
            break

    return float(a), float(b)


def apply_platt(scores: Any, a: float, b: float) -> np.ndarray:
    s = _as_1d_float(scores)
    z = np.clip(a * s + b, -40.0, 40.0)
    return 1.0 / (1.0 + np.exp(-z))


def shift_platt_to_threshold(a: float, operating_threshold: float) -> float:
    """Returns intercept b so P(same | operating_threshold) = 0.50."""
    return float(-a * operating_threshold)


def compute_brier(probs: Any, labels: Any) -> float:
    p = np.clip(_as_1d_float(probs), 0.0, 1.0)
    y = _as_1d_bool(labels).astype(np.float64)
    return float(np.mean((p - y) ** 2))


def compute_ece(probs: Any, labels: Any, n_bins: int = 15) -> float:
    p = np.clip(_as_1d_float(probs), 0.0, 1.0)
    y = _as_1d_bool(labels).astype(np.float64)
    edges = np.linspace(0.0, 1.0, n_bins + 1)
    ece = 0.0
    n = float(p.size)
    for idx in range(n_bins):
        lo, hi = edges[idx], edges[idx + 1]
        if idx == n_bins - 1:
            mask = (p >= lo) & (p <= hi)
        else:
            mask = (p >= lo) & (p < hi)
        cnt = int(mask.sum())
        if cnt > 0:
            ece += (cnt / n) * abs(float(np.mean(y[mask])) - float(np.mean(p[mask])))
    return float(ece)


def reliability_bins(probs: Any, labels: Any, n_bins: int = 10) -> dict[str, list[float | int]]:
    p = np.clip(_as_1d_float(probs), 0.0, 1.0)
    y = _as_1d_bool(labels).astype(np.float64)
    edges = np.linspace(0.0, 1.0, n_bins + 1)
    mean_pred: list[float] = []
    frac_pos: list[float] = []
    counts: list[int] = []
    for idx in range(n_bins):
        lo, hi = edges[idx], edges[idx + 1]
        mask = (p >= lo) & (p <= hi) if idx == n_bins - 1 else (p >= lo) & (p < hi)
        cnt = int(mask.sum())
        if cnt > 0:
            mean_pred.append(float(np.mean(p[mask])))
            frac_pos.append(float(np.mean(y[mask])))
            counts.append(cnt)
    return {"mean_predicted": mean_pred, "fraction_positive": frac_pos, "counts": counts}


def evaluate_open_set_identification(
    gallery_embs: np.ndarray,
    gallery_ids: list[str] | np.ndarray,
    probe_embs: np.ndarray,
    probe_ids: list[str] | np.ndarray,
    target_fpir: float = 0.01,
) -> dict[str, Any]:
    """Evaluates closed-set Rank-1/Rank-5, mated margins, and open-set FNIR@FPIR."""
    g_emb = np.asarray(gallery_embs, dtype=np.float64)
    p_emb = np.asarray(probe_embs, dtype=np.float64)
    g_ids = np.asarray(gallery_ids)
    p_ids = np.asarray(probe_ids)

    if g_emb.ndim != 2 or p_emb.ndim != 2 or g_emb.shape[1] != p_emb.shape[1]:
        raise ValueError("Gallery and probe embeddings must be 2D arrays with equal dimension")
    if len(np.unique(g_ids)) != len(g_ids):
        raise ValueError("Gallery IDs must be unique (1 enrollment template per identity)")

    id_to_col = {gid: idx for idx, gid in enumerate(g_ids)}
    is_mated = np.asarray([pid in id_to_col for pid in p_ids], dtype=bool)
    if not np.any(is_mated):
        raise ValueError("At least one mated probe required")

    sims = p_emb @ g_emb.T  # (P, G)
    top_order = np.argsort(-sims, axis=1)
    top1_col = top_order[:, 0]
    top1_sim = sims[np.arange(sims.shape[0]), top1_col]

    mated_idx = np.where(is_mated)[0]
    mated_true_col = np.asarray([id_to_col[p_ids[i]] for i in mated_idx])
    mated_top1_correct = top1_col[mated_idx] == mated_true_col
    rank1 = float(np.mean(mated_top1_correct))

    k5 = min(5, g_emb.shape[0])
    rank5 = float(np.mean([mated_true_col[j] in top_order[mated_idx[j], :k5] for j in range(len(mated_idx))]))

    if g_emb.shape[0] >= 2:
        top2_sim = sims[mated_idx, top_order[mated_idx, 1]]
        margins = sims[mated_idx, top1_col[mated_idx]] - top2_sim
        margin_p10 = float(np.percentile(margins, 10))
        margin_p50 = float(np.percentile(margins, 50))
    else:
        margin_p10 = float("nan")
        margin_p50 = float("nan")

    nonmated_idx = np.where(~is_mated)[0]
    fnir_at_fpir: float | None = None
    fpir_thresh: float | None = None
    if nonmated_idx.size > 0:
        nonmated_max = top1_sim[nonmated_idx]
        # Smallest threshold tau such that fraction(nonmated_max >= tau) <= target_fpir
        candidates = np.unique(np.r_[nonmated_max, float(nonmated_max.max()) + 1e-6])
        chosen_tau = float(candidates[-1])
        for tau in candidates:
            fpir = float(np.mean(nonmated_max >= tau))
            if fpir <= target_fpir + 1e-12:
                chosen_tau = float(tau)
                break
        mated_max = top1_sim[mated_idx]
        mated_miss = (mated_max < chosen_tau) | (~mated_top1_correct)
        fnir_at_fpir = round(float(np.mean(mated_miss)), 6)
        fpir_thresh = round(chosen_tau, 6)

    return {
        "gallery_size": int(g_emb.shape[0]),
        "n_mated_probes": int(mated_idx.size),
        "n_nonmated_probes": int(nonmated_idx.size),
        "rank1": round(rank1, 6),
        "rank5": round(rank5, 6),
        "fnir_at_fpir": fnir_at_fpir,
        "fpir_target": target_fpir,
        "fpir_threshold": fpir_thresh,
        "margin_p10": round(margin_p10, 6) if math.isfinite(margin_p10) else None,
        "margin_p50": round(margin_p50, 6) if math.isfinite(margin_p50) else None,
    }


def compute_iso_pad_metrics(
    real_scores: Any,
    labels: Any,
    pai_types: list[str] | np.ndarray,
    threshold: float,
    person_ids: list[str] | np.ndarray | None = None,
    n_boot: int = 1000,
    seed: int = 42,
) -> dict[str, Any]:
    """Computes ISO/IEC 30107-3 PAD metrics (labels: 1=bonafide, 0=attack)."""
    s = _as_1d_float(real_scores)
    y = _as_1d_bool(labels)
    pais = np.asarray([str(p).strip().lower() for p in pai_types])
    if s.size != y.size or pais.size != y.size:
        raise ValueError("real_scores, labels, and pai_types must have equal length")

    def _eval_slice(idx: np.ndarray) -> tuple[float, float, float, dict[str, float]]:
        ss, yy, pp = s[idx], y[idx], pais[idx]
        if not np.any(yy) or not np.any(~yy):
            raise ValueError("Bootstrap sample missing bonafide or attack class")
        bpcer_val = float(np.mean(ss[yy] < threshold))
        apcer_map: dict[str, float] = {}
        for pai in sorted(set(pp[~yy])):
            mask = (~yy) & (pp == pai)
            apcer_map[pai] = float(np.mean(ss[mask] >= threshold))
        apcer_val = max(apcer_map.values())
        acer_val = 0.5 * (apcer_val + bpcer_val)
        return apcer_val, bpcer_val, acer_val, apcer_map

    full_idx = np.arange(s.size)
    apcer, bpcer, acer, apcer_by_pai = _eval_slice(full_idx)
    curve = compute_roc_det(s, y)

    # BPCER at APCER <= 5% and <= 1%
    bpcer_at_5pct = None
    bpcer_at_1pct = None
    attack_mask = ~y
    bonafide_scores = s[y]
    for tau in np.sort(np.unique(np.r_[s, threshold, float(s.max()) + 1e-6])):
        worst_apcer = max(float(np.mean(s[attack_mask & (pais == p)] >= tau)) for p in set(pais[attack_mask]))
        bp_val = float(np.mean(bonafide_scores < tau))
        if bpcer_at_5pct is None and worst_apcer <= 0.05 + 1e-12:
            bpcer_at_5pct = round(bp_val, 6)
        if bpcer_at_1pct is None and worst_apcer <= 0.01 + 1e-12:
            bpcer_at_1pct = round(bp_val, 6)

    apcer_ci = bootstrap_metric_ci(lambda idx: _eval_slice(idx)[0], s.size, groups=person_ids, n_boot=n_boot, seed=seed)
    bpcer_ci = bootstrap_metric_ci(lambda idx: _eval_slice(idx)[1], s.size, groups=person_ids, n_boot=n_boot, seed=seed + 1)
    acer_ci = bootstrap_metric_ci(lambda idx: _eval_slice(idx)[2], s.size, groups=person_ids, n_boot=n_boot, seed=seed + 2)

    return {
        "threshold": round(float(threshold), 6),
        "n_bonafide": int(y.sum()),
        "n_attack": int((~y).sum()),
        "apcer": round(apcer, 6),
        "apcer_ci95": [round(apcer_ci[0], 6), round(apcer_ci[1], 6)],
        "apcer_by_pai": {k: round(v, 6) for k, v in apcer_by_pai.items()},
        "bpcer": round(bpcer, 6),
        "bpcer_ci95": [round(bpcer_ci[0], 6), round(bpcer_ci[1], 6)],
        "acer": round(acer, 6),
        "acer_ci95": [round(acer_ci[0], 6), round(acer_ci[1], 6)],
        "eer_pad": round(curve["eer"], 6),
        "eer_threshold": round(curve["eer_threshold"], 6),
        "bpcer_at_apcer_5pct": bpcer_at_5pct,
        "bpcer_at_apcer_1pct": bpcer_at_1pct,
    }
