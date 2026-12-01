from __future__ import annotations

from fastapi import FastAPI, File, HTTPException, Query, UploadFile
from fastapi.responses import JSONResponse

from ai.pipeline import (
    DEFAULT_PAD_THRESHOLD,
    PAD_VERSION,
    BiometricError,
    BiometricPipeline,
    decode_image_bgr,
)

app = FastAPI(
    title="IriAegis Biometric Inference Service",
    description="Dịch vụ phát hiện khuôn mặt, căn chỉnh 5 điểm Umeyama, chống giả mạo MiniFASNetV2 và trích xuất vector ArcFace 512 chiều.",
    version="1.2.0",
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
        "model_loaded": pipeline.pad_path.name,
        "pad_version": PAD_VERSION,
        "embedding_model": pipeline.embed_path.name,
        "embed_backend": pipeline.embed_backend,
        "model_version": pipeline.model_version,
        "embedding_dim": pipeline.embedding_dim,
        "pad_threshold": DEFAULT_PAD_THRESHOLD,
        "match_threshold": pipeline.match_threshold,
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
async def embed_face(file: UploadFile = File(...), mode: str = Query("enroll")) -> dict[str, object]:
    if not file.content_type or not file.content_type.startswith("image/"):
        raise BiometricError(422, "INVALID_IMAGE", "Tệp gửi lên phải là ảnh JPEG hoặc PNG.")
    image_bgr = decode_image_bgr(await file.read())
    return pipeline.embed_image(image_bgr, mode=mode)


@app.post("/api/v1/verify-liveness-and-embed")
async def verify_liveness_and_embed(
    file: UploadFile = File(...),
    threshold: float = Query(DEFAULT_PAD_THRESHOLD),
    mode: str = Query("verify"),
) -> dict[str, object]:
    if not file.content_type or not file.content_type.startswith("image/"):
        raise BiometricError(422, "INVALID_IMAGE", "Tệp gửi lên phải là ảnh JPEG hoặc PNG.")
    image_bgr = decode_image_bgr(await file.read())
    return pipeline.verify_liveness_and_embed(image_bgr, pad_threshold=threshold, mode=mode)
