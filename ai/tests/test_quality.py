from __future__ import annotations

import numpy as np
import pytest

from ai.errors import BiometricError
from ai.quality import assess_face_quality, estimate_head_pose


class _Lm:
    def __init__(self, x: float, y: float) -> None:
        self.x = x
        self.y = y


def _frontal_landmarks() -> list[_Lm]:
    lms = [_Lm(0.5, 0.5) for _ in range(478)]
    lms[1] = _Lm(0.50, 0.52)
    lms[152] = _Lm(0.50, 0.75)
    lms[33] = _Lm(0.35, 0.41)
    lms[263] = _Lm(0.65, 0.41)
    lms[61] = _Lm(0.41, 0.62)
    lms[291] = _Lm(0.59, 0.62)
    return lms


def _good_5pts() -> np.ndarray:
    return np.array(
        [[70.0, 82.0], [130.0, 82.0], [100.0, 104.0], [82.0, 124.0], [118.0, 124.0]],
        dtype=np.float32,
    )


def _textured_face_112() -> np.ndarray:
    rng = np.random.default_rng(7)
    base = np.full((112, 112, 3), 128, dtype=np.uint8)
    noise = rng.integers(-35, 36, size=(112, 112, 3))
    return np.clip(base.astype(np.int16) + noise, 0, 255).astype(np.uint8)


def test_assess_face_quality_accepts_sharp_frontal_lit_face() -> None:
    img = np.full((200, 200, 3), 128, dtype=np.uint8)
    metrics = assess_face_quality(img, _textured_face_112(), _frontal_landmarks(), _good_5pts(), mode="enroll")
    assert 0.0 < metrics["quality_score"] <= 1.0
    assert metrics["blur_score"] > 20.0
    assert abs(metrics["yaw_deg"]) < 15.0
    assert abs(metrics["pitch_deg"]) < 20.0


def test_assess_face_quality_rejects_blurry_and_dark_and_small_faces() -> None:
    img = np.full((200, 200, 3), 128, dtype=np.uint8)
    flat_blurry = np.full((112, 112, 3), 128, dtype=np.uint8)
    with pytest.raises(BiometricError) as blur_err:
        assess_face_quality(img, flat_blurry, _frontal_landmarks(), _good_5pts(), mode="enroll")
    assert blur_err.value.code == "FACE_BLURRY"

    dark = np.clip(_textured_face_112().astype(np.int16) - 110, 0, 255).astype(np.uint8)
    with pytest.raises(BiometricError) as dark_err:
        assess_face_quality(img, dark, _frontal_landmarks(), _good_5pts(), mode="enroll")
    assert dark_err.value.code == "FACE_POOR_LIGHTING"

    tiny_pts = _good_5pts() * 0.25
    with pytest.raises(BiometricError) as small_err:
        assess_face_quality(img, _textured_face_112(), _frontal_landmarks(), tiny_pts, mode="enroll")
    assert small_err.value.code == "FACE_TOO_SMALL"


def test_estimate_head_pose_returns_bounded_angles() -> None:
    yaw, pitch, roll = estimate_head_pose(_frontal_landmarks(), 200, 200)
    assert -90.0 <= yaw <= 90.0
    assert -90.0 <= pitch <= 90.0
    assert -90.0 <= roll <= 90.0
