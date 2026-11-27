from __future__ import annotations

from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import cv2
import numpy as np
import pytest
from fastapi.testclient import TestClient

from ai.main import app, pipeline
from ai.pipeline import EMBEDDING_DIM, MODEL_VERSION, BiometricError, FaceBox, cosine_similarity, liveness_crop_bounds

client = TestClient(app)


def _encode_png(image_bgr: np.ndarray) -> bytes:
    ok, buf = cv2.imencode(".png", image_bgr)
    assert ok
    return buf.tobytes()


def test_health_exposes_models_and_hashes() -> None:
    res = client.get("/health")
    assert res.status_code == 200
    body = res.json()
    assert body["status"] == "online"
    assert body["model_version"] == MODEL_VERSION
    assert body["embedding_dim"] == EMBEDDING_DIM
    assert len(body["hashes"]["pad_sha256"]) == 64
    assert len(body["hashes"]["embed_sha256"]) == 64
    assert len(body["hashes"]["landmarker_sha256"]) == 64


def test_liveness_crop_bounds_clamps_within_image() -> None:
    box = FaceBox(100, 80, 120, 140)
    crop = liveness_crop_bounds(box, 320, 280)
    assert crop.x >= 0 and crop.y >= 0
    assert crop.x + crop.width <= 320
    assert crop.y + crop.height <= 280


def test_embedding_extraction_unit_norm_and_thread_safety() -> None:
    rng = np.random.default_rng(42)
    crop_a = rng.integers(40, 210, size=(160, 160, 3), dtype=np.uint8)
    crop_b = np.flip(crop_a, axis=0).copy()

    emb_a1 = pipeline.extract_embedding_crop(crop_a)
    emb_a2 = pipeline.extract_embedding_crop(crop_a)
    emb_b = pipeline.extract_embedding_crop(crop_b)

    assert len(emb_a1) == EMBEDDING_DIM
    assert abs(np.linalg.norm(emb_a1) - 1.0) < 1e-5
    assert cosine_similarity(emb_a1, emb_a2) == pytest.approx(1.0, abs=1e-6)
    assert cosine_similarity(emb_a1, emb_b) < 0.999

    with ThreadPoolExecutor(max_workers=4) as pool:
        results = list(pool.map(pipeline.extract_embedding_crop, [crop_a] * 8))
    for vec in results:
        assert cosine_similarity(emb_a1, vec) == pytest.approx(1.0, abs=1e-6)


def test_passive_liveness_backward_compatible() -> None:
    blank = np.full((120, 120, 3), 128, dtype=np.uint8)
    res = client.post("/api/v1/predict-liveness", files={"file": ("crop.png", _encode_png(blank), "image/png")})
    assert res.status_code == 200
    data = res.json()
    assert data["status"] == "success"
    assert data["result"] in ("REAL", "FAKE")
    assert isinstance(data["is_real"], bool)
    assert 0.0 <= data["real_score"] <= 1.0


def test_embed_and_verify_reject_blank_or_corrupt_images() -> None:
    blank = np.zeros((240, 240, 3), dtype=np.uint8)
    res_no_face = client.post("/api/v1/embed", files={"file": ("blank.png", _encode_png(blank), "image/png")})
    assert res_no_face.status_code == 422
    assert res_no_face.json()["error"]["code"] == "NO_FACE"

    res_corrupt = client.post("/api/v1/verify-liveness-and-embed", files={"file": ("bad.png", b"not-an-image", "image/png")})
    assert res_corrupt.status_code == 422
    assert res_corrupt.json()["error"]["code"] == "INVALID_IMAGE"


def test_real_face_fixture_end_to_end_if_available() -> None:
    admin_ref = Path(r"D:\Study\Project_HKDN\IrisSample-IriAegis-26T\debug-admin-ref.jpg")
    other_ref = Path(r"D:\Study\Project_HKDN\IrisSample-IriAegis-26T\debug-superadmin-ref.jpg")
    if not admin_ref.exists():
        pytest.skip("No local face sample outside repo")

    raw = admin_ref.read_bytes()
    res_embed = client.post("/api/v1/embed", files={"file": ("face.jpg", raw, "image/jpeg")})
    assert res_embed.status_code == 200
    emb = res_embed.json()["embedding"]
    assert len(emb) == EMBEDDING_DIM

    res_verify = client.post("/api/v1/verify-liveness-and-embed", files={"file": ("face.jpg", raw, "image/jpeg")})
    assert res_verify.status_code == 200
    verified = res_verify.json()
    assert cosine_similarity(emb, verified["embedding"]) > 0.999
    assert "is_real" in verified["liveness"]

    if other_ref.exists():
        res_other = client.post("/api/v1/embed", files={"file": ("other.jpg", other_ref.read_bytes(), "image/jpeg")})
        assert res_other.status_code == 200
        assert cosine_similarity(emb, res_other.json()["embedding"]) < 0.75

    img = cv2.imdecode(np.frombuffer(raw, dtype=np.uint8), cv2.IMREAD_COLOR)
    two_faces = np.hstack([img, img])
    res_multi = client.post("/api/v1/embed", files={"file": ("two.png", _encode_png(two_faces), "image/png")})
    assert res_multi.status_code == 422
    assert res_multi.json()["error"]["code"] == "MULTIPLE_FACES"
