from __future__ import annotations

from fastapi import FastAPI, File, HTTPException, Query, UploadFile
from fastapi.responses import JSONResponse

from ai.pipeline import (
    DEFAULT_MATCH_THRESHOLD,
    DEFAULT_PAD_THRESHOLD,
    EMBEDDING_DIM,
    MODEL_VERSION,
    PAD_VERSION,
    BiometricError,
    BiometricPipeline,
    decode_image_bgr,
)

app = FastAPI(
    title="IriAegis Biometric Inference Service",
    description="Dịch vụ phát hiện khuôn mặt, chống giả mạo MiniFASNetV2 và trích xuất vector MobileFaceNet 192 chiều.",
    version="1.1.0",
)

pipeline = BiometricPipeline()


@app.exception_handler(BiometricError)
async def handle_biometric_error(_request, error: BiometricError) -> JSONResponse:
    return JSONResponse(
        status_code=error.status,
        content={"error": {"code": error.code, "message": error.message}},
    )


@app.get("/")
@app.get("/health")
def health() -> dict[str, object]:
    return {
        "status": "online",
        "service": "IriAegis Biometric Inference Service",
        "model_loaded": "2.7_80x80_MiniFASNetV2.pth",
        "pad_version": PAD_VERSION,
        "embedding_model": "mobile_face_net.tflite",
        "model_version": MODEL_VERSION,
        "embedding_dim": EMBEDDING_DIM,
        "pad_threshold": DEFAULT_PAD_THRESHOLD,
        "match_threshold": DEFAULT_MATCH_THRESHOLD,
        "hashes": pipeline.hashes,
    }


@app.post("/api/v1/predict-liveness")
async def predict_liveness(
    file: UploadFile = File(...),
    threshold: float = Query(DEFAULT_PAD_THRESHOLD),
) -> dict[str, object]:
    if not file.content_type or not file.content_type.startswith("image/"):
        raise HTTPException(status_code=400, detail="File tải lên phải là hình ảnh (JPEG/PNG)")
    contents = await file.read()
    try:
        image_bgr = decode_image_bgr(contents)
    except BiometricError as error:
        raise HTTPException(status_code=400, detail=error.message) from error
    return pipeline.predict_pad_crop(image_bgr, threshold=threshold)


@app.post("/api/v1/embed")
async def embed_face(file: UploadFile = File(...)) -> dict[str, object]:
    if not file.content_type or not file.content_type.startswith("image/"):
        raise BiometricError(422, "INVALID_IMAGE", "Tệp gửi lên phải là ảnh JPEG hoặc PNG.")
    image_bgr = decode_image_bgr(await file.read())
    return pipeline.embed_image(image_bgr)


@app.post("/api/v1/verify-liveness-and-embed")
async def verify_liveness_and_embed(
    file: UploadFile = File(...),
    threshold: float = Query(DEFAULT_PAD_THRESHOLD),
) -> dict[str, object]:
    if not file.content_type or not file.content_type.startswith("image/"):
        raise BiometricError(422, "INVALID_IMAGE", "Tệp gửi lên phải là ảnh JPEG hoặc PNG.")
    image_bgr = decode_image_bgr(await file.read())
    return pipeline.verify_liveness_and_embed(image_bgr, pad_threshold=threshold)
