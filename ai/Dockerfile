# Build context is the repository root: the face landmarker model lives in public/.
FROM python:3.10-slim
RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        libegl1 libgl1 libgles2 libglib2.0-0 libgomp1 libsm6 libxcb1 libxext6 libxrender1 \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --create-home iriaegis
WORKDIR /app
COPY ai/requirements.txt ai/requirements.txt
RUN pip install --no-cache-dir -r ai/requirements.txt
COPY ai ai
COPY public/models/face-landmarker public/models/face-landmarker
USER iriaegis
EXPOSE 8000
CMD ["uvicorn", "ai.main:app", "--host", "0.0.0.0", "--port", "8000"]
