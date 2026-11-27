# Dịch vụ AI Sinh trắc học IriAegis (`ai/`)

Dịch vụ suy luận không trạng thái (stateless) phục vụ cả Web camera độc lập (`/api/v1/predict-liveness`) và Backend Java (`/api/v1/embed`, `/api/v1/verify-liveness-and-embed`).

## Thành phần & Model kế thừa
- **Phát hiện khuôn mặt:** MediaPipe `FaceLandmarker` đọc trực tiếp `../public/models/face-landmarker/face_landmarker.task` (từ chối ảnh không có mặt, nhiều mặt hoặc mặt quá nhỏ `< 48px`).
- **Chống giả mạo (PAD):** `MiniFASNetV2` (`models/2.7_80x80_MiniFASNetV2.pth`, crop tỷ lệ `2.7`, resize `80×80` BGR, ngưỡng mặc định `0.108` kế thừa từ nhánh liveness).
- **Trích đặc trưng 1:1:** `MobileFaceNet` (`models/mobile_face_net.tflite` chạy qua `ai-edge-litert`, crop mặt RGB `112×112`, chuẩn hóa `(x - 127.5) / 128.0`, xuất vector chuẩn hóa L2 **192 chiều**, phiên bản `mobilefacenet-192d-v1`, ngưỡng cosine tương đương `FaceMatchHelper.java` là `0.75`).

## Khởi chạy local (Python 3.10 + uv)
```powershell
uv venv ai/.venv --python 3.10
uv pip install --python ai/.venv/Scripts/python.exe -r ai/requirements.txt
.\ai\.venv\Scripts\python.exe -m uvicorn ai.main:app --host 127.0.0.1 --port 8000
```

## Kiểm thử & Benchmark (A01)
```powershell
.\ai\.venv\Scripts\python.exe -m pytest ai/tests -q
.\ai\.venv\Scripts\python.exe -m ai.benchmark
```
