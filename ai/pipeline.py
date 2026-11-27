from __future__ import annotations

import hashlib
import math
import os
import threading
import time
from dataclasses import dataclass
from pathlib import Path

import cv2
import mediapipe as mp
import numpy as np
import torch
import torch.nn.functional as F
from ai_edge_litert.interpreter import Interpreter
from mediapipe.tasks import python as mp_python
from mediapipe.tasks.python import vision as mp_vision

from ai.models.MiniFASNet import MiniFASNetV2

MODEL_VERSION = "mobilefacenet-192d-v1"
PAD_VERSION = "minifasnetv2-2.7-80x80"
EMBEDDING_DIM = 192
DEFAULT_PAD_THRESHOLD = 0.108
DEFAULT_MATCH_THRESHOLD = 0.75
MIN_FACE_PIXELS = 48

_AI_DIR = Path(__file__).resolve().parent
_DEFAULT_PAD_PATH = _AI_DIR / "models" / "2.7_80x80_MiniFASNetV2.pth"
_DEFAULT_EMBED_PATH = _AI_DIR / "models" / "mobile_face_net.tflite"
_DEFAULT_LANDMARKER_PATH = _AI_DIR.parent / "public" / "models" / "face-landmarker" / "face_landmarker.task"


class BiometricError(Exception):
    def __init__(self, status: int, code: str, message: str) -> None:
        super().__init__(message)
        self.status = status
        self.code = code
        self.message = message


@dataclass(frozen=True)
class FaceBox:
    x: int
    y: int
    width: int
    height: int

    def as_dict(self) -> dict[str, int]:
        return {"x": self.x, "y": self.y, "width": self.width, "height": self.height}


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest()


def decode_image_bgr(raw_bytes: bytes) -> np.ndarray:
    if not raw_bytes or len(raw_bytes) > 5 * 1024 * 1024:
        raise BiometricError(422, "INVALID_IMAGE", "Ảnh gửi lên phải là JPEG/PNG hợp lệ tối đa 5 MB.")
    arr = np.frombuffer(raw_bytes, dtype=np.uint8)
    image = cv2.imdecode(arr, cv2.IMREAD_COLOR)
    if image is None or image.ndim != 3 or image.shape[0] < 32 or image.shape[1] < 32:
        raise BiometricError(422, "INVALID_IMAGE", "Không giải mã được tệp ảnh.")
    if image.shape[0] * image.shape[1] > 20_000_000:
        raise BiometricError(422, "INVALID_IMAGE", "Kích thước ảnh vượt quá giới hạn 20 triệu pixel.")
    return image


def liveness_crop_bounds(box: FaceBox, img_w: int, img_h: int) -> FaceBox:
    scale = min((img_h - 1) / box.height, (img_w - 1) / box.width, 2.7)
    cx = box.x + box.width / 2.0
    cy = box.y + box.height / 2.0
    x0 = max(0, math.floor(cx - box.width * scale / 2.0))
    y0 = max(0, math.floor(cy - box.height * scale / 2.0))
    x1 = min(img_w, math.floor(cx + box.width * scale / 2.0) + 1)
    y1 = min(img_h, math.floor(cy + box.height * scale / 2.0) + 1)
    if x1 <= x0 or y1 <= y0:
        raise BiometricError(422, "FACE_OUT_OF_BOUNDS", "Khuôn mặt nằm ngoài vùng hợp lệ của ảnh.")
    return FaceBox(x0, y0, x1 - x0, y1 - y0)


def cosine_similarity(vec_a: list[float] | np.ndarray, vec_b: list[float] | np.ndarray) -> float:
    a = np.asarray(vec_a, dtype=np.float64)
    b = np.asarray(vec_b, dtype=np.float64)
    if a.shape != (EMBEDDING_DIM,) or b.shape != (EMBEDDING_DIM,):
        raise ValueError(f"Expected {EMBEDDING_DIM}-d vectors")
    denom = float(np.linalg.norm(a) * np.linalg.norm(b))
    if denom <= 1e-12:
        return 0.0
    return float(np.dot(a, b) / denom)


class BiometricPipeline:
    def __init__(
        self,
        pad_path: Path | None = None,
        embed_path: Path | None = None,
        landmarker_path: Path | None = None,
    ) -> None:
        self.pad_path = Path(os.getenv("IRIAEGIS_PAD_MODEL", pad_path or _DEFAULT_PAD_PATH))
        self.embed_path = Path(os.getenv("IRIAEGIS_EMBED_MODEL", embed_path or _DEFAULT_EMBED_PATH))
        self.landmarker_path = Path(os.getenv("IRIAEGIS_LANDMARKER_MODEL", landmarker_path or _DEFAULT_LANDMARKER_PATH))

        self.hashes = {
            "pad_sha256": sha256_file(self.pad_path),
            "embed_sha256": sha256_file(self.embed_path),
            "landmarker_sha256": sha256_file(self.landmarker_path),
        }

        self._device = torch.device("cpu")
        self._pad_model = MiniFASNetV2(conv6_kernel=(5, 5)).to(self._device)
        state_dict = torch.load(self.pad_path, map_location=self._device, weights_only=True)
        cleaned = {k.removeprefix("module."): v for k, v in state_dict.items()}
        self._pad_model.load_state_dict(cleaned)
        self._pad_model.eval()

        self._tflite_lock = threading.Lock()
        self._tflite = Interpreter(model_path=str(self.embed_path), num_threads=2)
        self._tflite.allocate_tensors()
        self._input_index = self._tflite.get_input_details()[0]["index"]
        self._output_index = self._tflite.get_output_details()[0]["index"]

        self._landmarker_lock = threading.Lock()
        options = mp_vision.FaceLandmarkerOptions(
            base_options=mp_python.BaseOptions(model_asset_path=str(self.landmarker_path)),
            running_mode=mp_vision.RunningMode.IMAGE,
            num_faces=2,
            min_face_detection_confidence=0.5,
            min_face_presence_confidence=0.5,
        )
        self._landmarker = mp_vision.FaceLandmarker.create_from_options(options)

    def detect_single_face(self, image_bgr: np.ndarray) -> FaceBox:
        img_h, img_w = image_bgr.shape[:2]
        rgb = np.ascontiguousarray(cv2.cvtColor(image_bgr, cv2.COLOR_BGR2RGB))
        mp_image = mp.Image(image_format=mp.ImageFormat.SRGB, data=rgb)
        with self._landmarker_lock:
            result = self._landmarker.detect(mp_image)
        faces = result.face_landmarks or []
        if len(faces) == 0:
            raise BiometricError(422, "NO_FACE", "Không phát hiện khuôn mặt trong ảnh. Hãy nhìn thẳng và đủ sáng.")
        if len(faces) > 1:
            raise BiometricError(422, "MULTIPLE_FACES", "Phát hiện nhiều hơn một khuôn mặt trong khung hình.")

        landmarks = faces[0]
        xs = [lm.x * img_w for lm in landmarks]
        ys = [lm.y * img_h for lm in landmarks]
        raw_x0, raw_x1 = min(xs), max(xs)
        raw_y0, raw_y1 = min(ys), max(ys)
        raw_w = raw_x1 - raw_x0
        raw_h = raw_y1 - raw_y0

        x0 = max(0, int(math.floor(raw_x0 - 0.08 * raw_w)))
        y0 = max(0, int(math.floor(raw_y0 - 0.15 * raw_h)))
        x1 = min(img_w, int(math.ceil(raw_x1 + 0.08 * raw_w)))
        y1 = min(img_h, int(math.ceil(raw_y1 + 0.08 * raw_h)))
        width = x1 - x0
        height = y1 - y0
        if min(width, height) < MIN_FACE_PIXELS:
            raise BiometricError(422, "FACE_TOO_SMALL", "Khuôn mặt quá nhỏ hoặc ở quá xa camera.")
        return FaceBox(x0, y0, width, height)

    def predict_pad_crop(self, crop_bgr: np.ndarray, threshold: float = DEFAULT_PAD_THRESHOLD) -> dict[str, object]:
        resized = cv2.resize(crop_bgr, (80, 80))
        tensor = torch.from_numpy(resized).permute(2, 0, 1).unsqueeze(0).float().to(self._device)
        with torch.no_grad():
            outputs = self._pad_model(tensor)
            probs = F.softmax(outputs, dim=1).cpu().numpy()[0]
        real_score = float(probs[1])
        spoof_score = float(max(probs[0], probs[2]))
        is_real = real_score >= threshold
        return {
            "status": "success",
            "result": "REAL" if is_real else "FAKE",
            "is_real": is_real,
            "real_score": round(real_score, 4),
            "spoof_score": round(spoof_score, 4),
            "threshold_used": threshold,
            "message": "Xác thực người thật thành công" if is_real else "Cảnh báo: Phát hiện ảnh/video giả mạo!",
        }

    def extract_embedding_crop(self, face_bgr: np.ndarray) -> list[float]:
        face_rgb = cv2.cvtColor(face_bgr, cv2.COLOR_BGR2RGB)
        resized = cv2.resize(face_rgb, (112, 112), interpolation=cv2.INTER_LINEAR)
        normalized = ((resized.astype(np.float32) - 127.5) / 128.0)[np.newaxis, ...]
        with self._tflite_lock:
            self._tflite.set_tensor(self._input_index, normalized)
            self._tflite.invoke()
            raw = np.array(self._tflite.get_tensor(self._output_index)[0], dtype=np.float64, copy=True)
        norm = float(np.linalg.norm(raw))
        if not np.isfinite(norm) or norm <= 1e-12:
            raise BiometricError(500, "EMBEDDING_FAILED", "Không trích xuất được đặc trưng khuôn mặt hợp lệ.")
        unit = (raw / norm).astype(np.float32)
        return [float(v) for v in unit]

    def embed_image(self, image_bgr: np.ndarray) -> dict[str, object]:
        started = time.perf_counter()
        box = self.detect_single_face(image_bgr)
        face_crop = image_bgr[box.y : box.y + box.height, box.x : box.x + box.width]
        embedding = self.extract_embedding_crop(face_crop)
        elapsed_ms = round((time.perf_counter() - started) * 1000.0, 2)
        return {
            "status": "success",
            "model_version": MODEL_VERSION,
            "dimensions": EMBEDDING_DIM,
            "embedding": embedding,
            "face_box": box.as_dict(),
            "latency_ms": elapsed_ms,
        }

    def verify_liveness_and_embed(
        self, image_bgr: np.ndarray, pad_threshold: float = DEFAULT_PAD_THRESHOLD
    ) -> dict[str, object]:
        started = time.perf_counter()
        box = self.detect_single_face(image_bgr)
        img_h, img_w = image_bgr.shape[:2]
        pad_box = liveness_crop_bounds(box, img_w, img_h)
        pad_crop = image_bgr[pad_box.y : pad_box.y + pad_box.height, pad_box.x : pad_box.x + pad_box.width]
        liveness = self.predict_pad_crop(pad_crop, threshold=pad_threshold)
        face_crop = image_bgr[box.y : box.y + box.height, box.x : box.x + box.width]
        embedding = self.extract_embedding_crop(face_crop)
        elapsed_ms = round((time.perf_counter() - started) * 1000.0, 2)
        return {
            "status": "success",
            "liveness": liveness,
            "model_version": MODEL_VERSION,
            "pad_version": PAD_VERSION,
            "dimensions": EMBEDDING_DIM,
            "embedding": embedding,
            "face_box": box.as_dict(),
            "latency_ms": elapsed_ms,
        }
