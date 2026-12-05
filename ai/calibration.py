from __future__ import annotations

import json
import math
from pathlib import Path

_DEFAULT_CALIBRATION_PATH = Path(__file__).resolve().parent / "models" / "calibration.json"

_DEFAULT_PROFILES: dict[str, tuple[float, float]] = {
    "arcface-w600k-mbf-512d": (18.0, -7.2),
    "mobilefacenet-192d-v1": (18.0, -13.5),
}


def load_calibration_profiles(path: Path = _DEFAULT_CALIBRATION_PATH) -> dict[str, tuple[float, float]]:
    profiles = dict(_DEFAULT_PROFILES)
    if path.is_file():
        try:
            raw = json.loads(path.read_text(encoding="utf-8"))
            for version, cfg in raw.items():
                if isinstance(cfg, dict) and "a" in cfg and "b" in cfg:
                    profiles[version] = (float(cfg["a"]), float(cfg["b"]))
        except (OSError, ValueError, TypeError):
            pass
    return profiles


def calibrate_similarity(
    raw_cosine: float,
    model_version: str = "arcface-w600k-mbf-512d",
    profiles: dict[str, tuple[float, float]] | None = None,
) -> float:
    """Maps raw cosine similarity to calibrated posterior match probability in [0, 1] via Platt sigmoid."""
    table = profiles or load_calibration_profiles()
    if model_version in table:
        a, b = table[model_version]
    elif model_version.startswith("mobilefacenet"):
        a, b = table["mobilefacenet-192d-v1"]
    else:
        a, b = table["arcface-w600k-mbf-512d"]

    z = max(-40.0, min(40.0, a * float(raw_cosine) + b))
    return round(1.0 / (1.0 + math.exp(-z)), 4)
