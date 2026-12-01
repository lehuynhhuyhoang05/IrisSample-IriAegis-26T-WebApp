from __future__ import annotations

import math
from dataclasses import dataclass
from pathlib import Path

import cv2
import numpy as np
import onnxruntime as ort

from ai.errors import BiometricError

PAD_VERSION = "minifasnet-onnx-ensemble-2.7-4.0"
DEFAULT_PAD_THRESHOLD = 0.108

_AI_DIR = Path(__file__).resolve().parent
_DEFAULT_PAD_27_PATH = _AI_DIR / "models" / "minifasnetv2_2.7_80x80.onnx"
_DEFAULT_PAD_40_PATH = _AI_DIR / "models" / "minifasnetv1se_4.0_80x80.onnx"


@dataclass(frozen=True)
class PadBox:
    x: int
    y: int
    width: int
    height: int

    def as_dict(self) -> dict[str, int]:
        return {"x": self.x, "y": self.y, "width": self.width, "height": self.height}


def crop_for_scale(box: object, img_w: int, img_h: int, scale: float) -> PadBox:
    """Clamped center-crop at Silent-Face-Anti-Spoofing context scale (e.g. 2.7x or 4.0x)."""
    bx = float(getattr(box, "x"))
    by = float(getattr(box, "y"))
    bw = float(getattr(box, "width"))
    bh = float(getattr(box, "height"))
    if bw <= 0 or bh <= 0 or img_w <= 1 or img_h <= 1:
        raise BiometricError(422, "FACE_OUT_OF_BOUNDS", "Khuôn mặt nằm ngoài vùng hợp lệ của ảnh.")

    effective_scale = min((img_h - 1) / bh, (img_w - 1) / bw, float(scale))
    cx = bx + bw / 2.0
    cy = by + bh / 2.0
    x0 = max(0, math.floor(cx - bw * effective_scale / 2.0))
    y0 = max(0, math.floor(cy - bh * effective_scale / 2.0))
    x1 = min(img_w, math.floor(cx + bw * effective_scale / 2.0) + 1)
    y1 = min(img_h, math.floor(cy + bh * effective_scale / 2.0) + 1)
    if x1 <= x0 or y1 <= y0:
        raise BiometricError(422, "FACE_OUT_OF_BOUNDS", "Khuôn mặt nằm ngoài vùng hợp lệ của ảnh.")
    return PadBox(x0, y0, x1 - x0, y1 - y0)


def _softmax(logits: np.ndarray) -> np.ndarray:
    shifted = logits - np.max(logits)
    exp = np.exp(shifted)
    return exp / np.sum(exp)


class MultiScaleOnnxPad:
    """Pure-ONNX multi-scale presentation attack detector (MiniFASNetV2 2.7x + MiniFASNetV1SE 4.0x)."""

    def __init__(
        self,
        pad_27_path: Path | None = None,
        pad_40_path: Path | None = None,
    ) -> None:
        self.pad_27_path = Path(pad_27_path or _DEFAULT_PAD_27_PATH)
        self.pad_40_path = Path(pad_40_path or _DEFAULT_PAD_40_PATH)

        opts = ort.SessionOptions()
        opts.intra_op_num_threads = 2
        opts.inter_op_num_threads = 1
        opts.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL

        self._sess_27 = ort.InferenceSession(str(self.pad_27_path), sess_options=opts, providers=["CPUExecutionProvider"])
        self._in_27 = self._sess_27.get_inputs()[0].name
        self._out_27 = self._sess_27.get_outputs()[0].name

        self._sess_40 = ort.InferenceSession(str(self.pad_40_path), sess_options=opts, providers=["CPUExecutionProvider"])
        self._in_40 = self._sess_40.get_inputs()[0].name
        self._out_40 = self._sess_40.get_outputs()[0].name

    @staticmethod
    def _infer_probs(session: ort.InferenceSession, input_name: str, output_name: str, crop_bgr: np.ndarray) -> np.ndarray:
        resized = cv2.resize(crop_bgr, (80, 80))
        tensor = resized.astype(np.float32).transpose(2, 0, 1)[np.newaxis, ...]
        logits = session.run([output_name], {input_name: tensor})[0][0]
        return _softmax(np.asarray(logits, dtype=np.float64))

    def _format_response(
        self,
        probs: np.ndarray,
        threshold: float,
        scales: dict[str, float] | None = None,
    ) -> dict[str, object]:
        real_score = float(probs[1])
        spoof_score = float(max(probs[0], probs[2]))
        is_real = real_score >= threshold
        payload: dict[str, object] = {
            "status": "success",
            "result": "REAL" if is_real else "FAKE",
            "is_real": is_real,
            "real_score": round(real_score, 4),
            "spoof_score": round(spoof_score, 4),
            "threshold_used": threshold,
            "pad_version": PAD_VERSION,
            "message": "Xác thực người thật thành công" if is_real else "Cảnh báo: Phát hiện ảnh/video giả mạo!",
        }
        if scales is not None:
            payload["scales"] = scales
        return payload

    def predict_single_crop(self, crop_bgr: np.ndarray, threshold: float = DEFAULT_PAD_THRESHOLD) -> dict[str, object]:
        probs = self._infer_probs(self._sess_27, self._in_27, self._out_27, crop_bgr)
        return self._format_response(probs, threshold=threshold)

    def predict_multiscale(
        self,
        image_bgr: np.ndarray,
        box: object,
        threshold: float = DEFAULT_PAD_THRESHOLD,
    ) -> dict[str, object]:
        img_h, img_w = image_bgr.shape[:2]
        b27 = crop_for_scale(box, img_w, img_h, 2.7)
        b40 = crop_for_scale(box, img_w, img_h, 4.0)

        crop_27 = image_bgr[b27.y : b27.y + b27.height, b27.x : b27.x + b27.width]
        crop_40 = image_bgr[b40.y : b40.y + b40.height, b40.x : b40.x + b40.width]

        p27 = self._infer_probs(self._sess_27, self._in_27, self._out_27, crop_27)
        p40 = self._infer_probs(self._sess_40, self._in_40, self._out_40, crop_40)
        avg = 0.5 * (p27 + p40)
        return self._format_response(
            avg,
            threshold=threshold,
            scales={"2.7": round(float(p27[1]), 4), "4.0": round(float(p40[1]), 4)},
        )
