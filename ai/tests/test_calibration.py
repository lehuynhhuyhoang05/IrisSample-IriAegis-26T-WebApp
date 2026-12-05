from __future__ import annotations

from ai.calibration import calibrate_similarity


def test_calibrate_similarity_separates_impostor_and_genuine_arcface() -> None:
    # 0.69 on old 192-D corresponds to low posterior; 0.12 on ArcFace 512-D is ~0% match
    impostor_arc = calibrate_similarity(0.12, "arcface-w600k-mbf-512d")
    genuine_arc = calibrate_similarity(0.60, "arcface-w600k-mbf-512d")
    assert impostor_arc < 0.02
    assert genuine_arc > 0.95


def test_calibrate_similarity_handles_legacy_192d_profile() -> None:
    assert calibrate_similarity(0.69, "mobilefacenet-192d-v1") < 0.30
    assert calibrate_similarity(0.88, "mobilefacenet-192d-v1") > 0.90
