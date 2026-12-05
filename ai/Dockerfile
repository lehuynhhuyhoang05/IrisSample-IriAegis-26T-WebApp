# syntax=docker/dockerfile:1.7
# Build context is the repository root: the face landmarker model lives in frontend/public/.
FROM python:3.10-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    OMP_NUM_THREADS=2 \
    OPENBLAS_NUM_THREADS=1 \
    MKL_NUM_THREADS=1

RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        libegl1 libgl1 libgles2 libglib2.0-0 libgomp1 libsm6 libxcb1 libxext6 libxrender1 \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --create-home iriaegis

WORKDIR /app
COPY ai/requirements-runtime.txt ai/requirements-runtime.txt
RUN --mount=type=cache,target=/root/.cache/pip \
    pip install --prefer-binary -r ai/requirements-runtime.txt

COPY ai/models ai/models
COPY ai/scripts/download_models.py ai/scripts/download_models.py
RUN python ai/scripts/download_models.py

COPY ai/__init__.py ai/alignment.py ai/calibration.py ai/errors.py ai/main.py ai/pad.py ai/pipeline.py ai/quality.py ai/
COPY frontend/public/models/face-landmarker frontend/public/models/face-landmarker

USER iriaegis
EXPOSE 8000
CMD ["uvicorn", "ai.main:app", "--host", "0.0.0.0", "--port", "8000"]
