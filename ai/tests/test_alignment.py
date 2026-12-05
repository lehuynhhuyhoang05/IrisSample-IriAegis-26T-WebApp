from __future__ import annotations

import numpy as np
import pytest

from ai.alignment import ARCFACE_DST_5PTS, align_face_112, extract_5pts_from_mediapipe
from ai.errors import BiometricError


class _Lm:
    def __init__(self, x: float, y: float) -> None:
        self.x = x
        self.y = y


def test_align_face_112_recovers_canonical_output_shape_under_rotation() -> None:
    img = np.zeros((240, 240, 3), dtype=np.uint8)
    # Apply a mild rotation + translation to canonical target coordinates to form source landmarks
    theta = np.deg2rad(15.0)
    scale = 1.4
    rot = np.array([[np.cos(theta), -np.sin(theta)], [np.sin(theta), np.cos(theta)]], dtype=np.float32)
    src = (ARCFACE_DST_5PTS @ rot.T) * scale + np.array([35.0, 25.0], dtype=np.float32)

    # Mark each source landmark pixel bright green
    for x, y in src:
        img[int(round(y)) - 1 : int(round(y)) + 2, int(round(x)) - 1 : int(round(x)) + 2] = (0, 255, 0)

    aligned = align_face_112(img, src)
    assert aligned.shape == (112, 112, 3)

    # Each landmark should now land right on ARCFACE_DST_5PTS inside aligned 112x112
    for dx, dy in ARCFACE_DST_5PTS:
        patch = aligned[int(round(dy)) - 2 : int(round(dy)) + 3, int(round(dx)) - 2 : int(round(dx)) + 3]
        assert int(patch[:, :, 1].max()) > 150


def test_align_face_112_rejects_degenerate_landmarks() -> None:
    img = np.zeros((120, 120, 3), dtype=np.uint8)
    with pytest.raises(BiometricError) as exc_info:
        align_face_112(img, np.zeros((5, 2), dtype=np.float32))
    assert exc_info.value.code == "ALIGNMENT_FAILED"


def test_extract_5pts_from_mediapipe_uses_iris_when_478_landmarks_present() -> None:
    lms = [_Lm(0.5, 0.5) for _ in range(478)]
    lms[468] = _Lm(0.35, 0.40)
    lms[473] = _Lm(0.65, 0.40)
    lms[1] = _Lm(0.50, 0.55)
    lms[61] = _Lm(0.40, 0.72)
    lms[291] = _Lm(0.60, 0.72)

    pts = extract_5pts_from_mediapipe(lms, 200, 200)
    assert pts.shape == (5, 2)
    assert pts[0, 0] == pytest.approx(70.0)
    assert pts[1, 0] == pytest.approx(130.0)
    assert pts[0, 0] < pts[1, 0]
    assert pts[3, 0] < pts[4, 0]
