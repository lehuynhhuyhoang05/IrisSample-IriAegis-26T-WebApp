# Kế hoạch AI Engineering, Computer Science & Bằng chứng Portfolio

**Trạng thái hiện tại (28/11/2026):** Phần ứng dụng full-stack (React 19 + Java 25 Spring Boot 4 + PostgreSQL 17/Flyway + FastAPI AI + Docker Compose + Cloudflare Tunnel + kiểm thử tự động 75 unit JS / 27 Java / 12 UI / 4 E2E) đã ổn định. Trọng tâm tiếp theo chuyển sang nâng cấp chiều sâu **AI Engineer** và **Computer Science / ML Systems**.

Tài liệu lý thuyết nền tảng gắn với mã nguồn nằm tại [Sổ tay AI & CS](ai-cs-study-guide.md).

---

## Vấn đề baseline đã phát hiện thực nghiệm

Thử nghiệm đối sánh thực tế trên `ai/pipeline.py` (baseline `mobilefacenet-192d-v1`, cắt bounding box không alignment) cho thấy:
- Ảnh người dùng Việt Nam đối sánh với ảnh chân dung Donald Trump vẫn cho **raw cosine = `0.69`** (từ chối đúng ở ngưỡng `0.75`, nhưng biên an toàn chỉ còn `0.06` — rất nguy hiểm cho Kiosk 1:N).
- **4 nguyên nhân gốc:** (1) thiếu 5-point Umeyama Face Alignment dù đã có 478 landmarks MediaPipe, (2) anisotropy của `mobile_face_net.tflite` 192-D, (3) hiển thị raw `cosine * 100%` chưa calibrate, (4) `DEFAULT_PAD_THRESHOLD = 0.108` chưa có benchmark ISO/IEC 30107-3 và global `threading.Lock()` khóa tuần tự inference.

---

## Lộ trình 4 Chặng phát triển AI & CS

### Chặng AI-1 — Độ chính xác cốt lõi & Sửa dứt điểm lỗi Impostor Overlap (`69%`)
- **Phạm vi:**
  1. Cài đặt **5-Point Umeyama Face Alignment** (`ai/alignment.py`) dùng trực tiếp 5 mốc từ MediaPipe 478 landmarks → warp chuẩn `112×112`.
  2. Nâng cấp encoder sang **ArcFace 512-D ONNX** (`w600k_mbf` hoặc `w600k_r50` trên `onnxruntime`, giữ migration DB `V14` hỗ trợ `model_version` mới và hướng dẫn re-enroll).
  3. Thêm **Face Quality Gate** (`ai/quality.py`): lọc ảnh mờ (`Laplacian variance`), lệch góc đầu (`solvePnP` yaw/pitch/roll), ánh sáng quá tối/cháy, khoảng cách đồng tử quá nhỏ.
  4. Thêm **Score Calibration** (`Platt/Logistic calibration`) trả về cả `raw_cosine` (cho audit/nghiên cứu) và `calibrated_confidence` (cho UI hiển thị).
- **Tiêu chí nghiệm thu:**
  - Test thực tế mặt người dùng vs Donald Trump: raw cosine tụt từ `0.69` xuống `< 0.20`, margin Genuine–Impostor tăng rõ rệt.
  - Pytest unit + integration kiểm tra alignment, quality gate (ảnh mờ / quay nghiêng bị từ chối rõ lý do) và xác minh 1:1 / 1:N đầu cuối.

### Chặng AI-2 — Biometric Evaluation & Benchmark chuẩn Khoa học (Bằng chứng CV)
- **Phạm vi:**
  1. Xây bộ công cụ đánh giá tái lập `ai/eval/` (chạy độc lập, ghi rõ Git SHA, model SHA-256, seed, split tách theo người).
  2. **Verification (1:1):** tính phân phối Genuine vs Impostor, vẽ **ROC & DET curve**, xuất **EER**, **TAR @ FAR = $10^{-3}$ / $10^{-4}$** kèm bootstrap confidence interval.
  3. **Identification (1:N):** mô phỏng mở rộng $N$, tính **Rank-1**, **FNIR @ FPIR = $10^{-2}$** và công thức chọn ngưỡng động theo kích thước lớp.
  4. **PAD (ISO/IEC 30107-3):** đo **APCER** (tách theo print / screen replay), **BPCER**, **ACER** trên tập dữ liệu có đồng ý (gồm laptop + Safari iPhone thật).
- **Tiêu chí nghiệm thu:**
  - Xuất báo cáo tự động (`docs/engineering/eval-report.md` + biểu đồ + JSON/CSV) so sánh **Baseline (`mobilefacenet-192d`) vs Upgraded (`arcface-512d + alignment`)** trên cùng một split.

### Chặng AI-3 — Chống giả mạo đa tầng (Multi-scale PAD + Cryptographic Challenge)
- **Phạm vi:**
  1. Chuyển `MiniFASNetV2 (2.7)` sang ONNX và ghép **Multi-scale Ensemble** với `MiniFASNetV1SE (4.0)` → loại bỏ hoàn toàn PyTorch khỏi runtime Docker AI (giảm dung lượng image & RAM).
  2. Bổ sung **Server-Issued Challenge Nonce** (TTL 30 giây, dùng 1 lần) liên kết Active Liveness (chớp mắt / quay đầu / flash) phía trình duyệt với phiên verify phía Java backend để chống replay attack.
  3. Hỗ trợ **Multi-sample Enrollment** (trung bình $L_2$-normalized của 3 ảnh góc thẳng/trái/phải) để giảm FRR thực tế.
- **Tiêu chí nghiệm thu:**
  - Giảm `ACER` đo được trên cùng tập test PAD của Chặng AI-2; test backend chứng minh không thể phát lại payload challenge cũ hoặc hết hạn.

### Chặng AI-4 — Computer Science & ML Systems (Vector Search + Concurrency + Quantization)
- **Phạm vi:**
  1. Nâng cấp PostgreSQL sang **`pgvector`** + chỉ mục **HNSW** cho tìm kiếm 1:N trong `BiometricVerification.java`; benchmark độ trễ truy vấn ở $N = 10^2, 10^4, 10^5$ so với linear scan $O(N\cdot d)$.
  2. Gỡ global lock `self._tflite_lock`, tối ưu `onnxruntime.InferenceSession` concurrent execution + thử nghiệm **INT8 Quantization**.
  3. Chạy load test (Locust / k6 / Python async) đo **P50 / P95 / P99 latency**, **RPS**, **RAM** và độ lệch accuracy sau quantization.
- **Tiêu chí nghiệm thu:**
  - Báo cáo benchmark A/B đầy đủ (FP32 vs INT8, Linear Scan vs HNSW, Serial Lock vs Concurrent ORT) lưu trong `docs/engineering/systems-benchmark.md`.

---

## Giao thức đánh giá & Quy tắc minh bạch cho CV

1. **Tách dữ liệu theo người (subject-disjoint split):** Không bao giờ để ảnh của cùng 1 người xuất hiện ở cả tập calibrate ngưỡng và tập test cuối.
2. **Báo cáo đầy đủ điều kiện đo:** Luôn ghi kèm số người, số phiên, thiết bị (webcam / iPhone Safari), phần cứng CPU, Git SHA và SHA-256 của weights.
3. **Minh bạch phần kế thừa vs tự xây:** Ghi rõ model pretrained/mã gốc kế thừa và phần tự thiết kế, đo đạc, tối ưu hóa. Chỉ đưa số liệu đã thực sự chạy và tái lập được vào CV.
