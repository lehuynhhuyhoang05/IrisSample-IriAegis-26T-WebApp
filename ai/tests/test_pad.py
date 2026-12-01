from __future__ import annotations

from pathlib import Path

import numpy as np
import pytest

from ai.pad import PAD_VERSION, MultiScaleOnnxPad, PadBox, crop_for_scale


def test_runtime_pipeline_has_zero_torch_dependency() -> None:
    ai_dir = Path(__file__).resolve().parent.parent
    for fname in ("pad.py", "pipeline.py", "main.py"):
        src = (ai_dir / fname).read_text(encoding="utf-8")
        assert "import torch" not in src
        assert "from torch" not in src


def test_crop_for_scale_handles_27_and_40_safely() -> None:
    box = PadBox(120, 80, 100, 120)
    b27 = crop_for_scale(box, 640, 480, 2.7)
    b40 = crop_for_scale(box, 640, 480, 4.0)
    assert b27.width <= b40.width
    assert b27.height <= b40.height
    for b in (b27, b40):
        assert b.x >= 0 and b.y >= 0
        assert b.x + b.width <= 640
        assert b.y + b.height <= 480


def test_multiscale_onnx_pad_returns_scale_breakdown() -> None:
    pad = MultiScaleOnnxPad()
    rng = np.random.default_rng(7)
    frame = rng.integers(30, 220, size=(480, 640, 3), dtype=np.uint8)
    box = PadBox(220, 140, 160, 180)

    multi = pad.predict_multiscale(frame, box, threshold=0.108)
    assert multi["pad_version"] == PAD_VERSION
    assert set(multi["scales"].keys()) == {"2.7", "4.0"}
    assert 0.0 <= multi["real_score"] <= 1.0
    assert 0.0 <= multi["spoof_score"] <= 1.0
    # Ensemble average matches mean of individual scales within rounding tolerance
    mean_scale = 0.5 * (multi["scales"]["2.7"] + multi["scales"]["4.0"])
    assert multi["real_score"] == pytest.approx(mean_scale, abs=2e-3)

    single = pad.predict_single_crop(frame[100:340, 180:420], threshold=0.108)
    assert single["pad_version"] == PAD_VERSION
    assert "scales" not in single
