from __future__ import annotations

import numpy as np
import pytest

from ai.eval.metrics import (
    apply_platt,
    compute_brier,
    compute_ece,
    compute_iso_pad_metrics,
    compute_roc_det,
    compute_verification_summary,
    evaluate_open_set_identification,
    fit_platt_scaling,
    shift_platt_to_threshold,
)


def test_verification_metrics_on_separable_and_overlapping_scores() -> None:
    scores = np.array([0.85, 0.80, 0.72, 0.65, 0.10, 0.05, -0.02, -0.10])
    labels = np.array([True, True, True, True, False, False, False, False])
    summary = compute_verification_summary(scores, labels, n_boot=200, seed=42)
    assert summary["auc_roc"] == 1.0
    assert summary["pr_auc"] == 1.0
    assert summary["eer"] == 0.0
    assert summary["tar_at_far_1e-3"] == 1.0

    rng = np.random.default_rng(7)
    gen = rng.normal(0.65, 0.12, size=400)
    imp = rng.normal(0.05, 0.12, size=400)
    s_mix = np.r_[gen, imp]
    y_mix = np.r_[np.ones(400, dtype=bool), np.zeros(400, dtype=bool)]
    curve = compute_roc_det(s_mix, y_mix)
    assert 0.0 < curve["eer"] < 0.05
    assert curve["auc_roc"] > 0.99


def test_platt_scaling_converges_and_improves_calibration() -> None:
    rng = np.random.default_rng(42)
    gen = rng.normal(0.60, 0.10, size=500)
    imp = rng.normal(0.05, 0.10, size=500)
    scores = np.r_[gen, imp]
    labels = np.r_[np.ones(500, dtype=bool), np.zeros(500, dtype=bool)]

    a, b = fit_platt_scaling(scores, labels)
    assert a > 5.0
    probs = apply_platt(scores, a, b)
    raw_clipped = np.clip(scores, 0.0, 1.0)
    assert compute_ece(probs, labels) < compute_ece(raw_clipped, labels)
    assert compute_brier(probs, labels) < compute_brier(raw_clipped, labels)

    b_deploy = shift_platt_to_threshold(a, 0.40)
    assert float(apply_platt([0.40], a, b_deploy)[0]) == pytest.approx(0.5, abs=1e-6)


def test_open_set_identification_computes_rank1_and_fnir_at_fpir() -> None:
    gallery = np.eye(4, dtype=np.float64)
    gallery_ids = ["id0", "id1", "id2", "id3"]

    # 3 mated probes matching id0, id1, id2 tightly; 2 non-mated probes matching weakly
    p0 = np.array([0.96, 0.28, 0.0, 0.0])
    p0 /= np.linalg.norm(p0)
    p1 = np.array([0.0, 0.95, 0.31, 0.0])
    p1 /= np.linalg.norm(p1)
    p2 = np.array([0.0, 0.0, 0.99, 0.14])
    p2 /= np.linalg.norm(p2)
    nm0 = np.array([0.30, 0.30, 0.30, 0.85])
    nm0 /= np.linalg.norm(nm0)
    nm1 = np.array([0.25, 0.25, 0.25, 0.90])
    nm1 /= np.linalg.norm(nm1)

    res = evaluate_open_set_identification(
        gallery_embs=gallery,
        gallery_ids=gallery_ids,
        probe_embs=np.vstack([p0, p1, p2, nm0, nm1]),
        probe_ids=["id0", "id1", "id2", "stranger0", "stranger1"],
        target_fpir=0.01,
    )
    assert res["rank1"] == 1.0
    assert res["rank5"] == 1.0
    assert res["fnir_at_fpir"] == 0.0


def test_iso_pad_metrics_uses_worst_case_pai_species() -> None:
    real_scores = [0.92, 0.85, 0.78, 0.05, 0.02, 0.25, 0.30]
    labels = [True, True, True, False, False, False, False]
    pais = ["none", "none", "none", "print", "print", "screen_replay", "screen_replay"]
    pids = ["p1", "p2", "p3", "p1", "p2", "p1", "p2"]

    pad = compute_iso_pad_metrics(real_scores, labels, pais, threshold=0.20, person_ids=pids, n_boot=200)
    assert pad["apcer_by_pai"]["print"] == 0.0
    assert pad["apcer_by_pai"]["screen_replay"] == 1.0
    assert pad["apcer"] == 1.0
    assert pad["bpcer"] == 0.0
    assert pad["acer"] == 0.5
