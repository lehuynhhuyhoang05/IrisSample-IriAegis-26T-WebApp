# Kế hoạch Kỹ thuật Chi tiết — Nâng cấp AI Engineering & Computer Science (IriAegis)

> **Tài liệu song hành:** Đọc [Sổ tay giải thích nâng cấp AI-1 → AI-4 & Từ điển thuật ngữ](ai-upgrade-guide.md) (viết dễ hiểu cho Full-Stack Dev) và [Sổ tay kiến thức AI & CS](ai-cs-study-guide.md) (đào sâu toán học, thuật toán và phỏng vấn).

---

## 1. Hiện trạng Baseline vs Kiến trúc Đích

### Những hạn chế đã đo được ở Baseline hiện tại (`feat/java-foundation` @ `f97d093`)

| Thành phần | Hiện trạng Baseline | Hạn chế thực tế đã xác nhận | Kiến trúc Đích (Sau AI-1 → AI-4) |
|---|---|---|---|
| **Face Alignment** | Cắt bounding box thô từ min/max 478 landmarks (`ai/pipeline.py:150`) | Méo tỷ lệ, lệch góc nghiêng đầu → giảm độ phân tách danh tính | **5-Point Umeyama Similarity Transform** warp chuẩn `112×112` |
| **Embedding Model** | `mobile_face_net.tflite` (**192-D**, 5.2 MB) | Anisotropy nặng: mặt người dùng vs Donald Trump ra **`0.69`**, đụng ngưỡng `DUPLICATE_ENROLL_THRESHOLD = 0.65` trong `BiometricMath.java`! | **ArcFace 512-D ONNX** (`w600k_mbf`, tải qua script SHA-256) chạy trên ONNX Runtime |
| **Quality Gate (FQA)** | Chỉ kiểm tra `min(w, h) >= 48px` | Cho phép đăng ký ảnh mờ, quay nghiêng $40^\circ$, ngược sáng | Kiểm tra **Blur (Laplacian)** + **Head Pose (`solvePnP` Yaw/Pitch/Roll)** + **Brightness** + **IOD** (mềm cho ảnh thẻ upload, chặn cứng `422` cho verify) |
| **Score Display** | In thô `Math.round(cosine * 100)%` | Sai bản chất thống kê, dễ gây hiểu nhầm cho giảng viên | Lưu `raw_cosine` trong DB, trả thêm **`face_confidence`** (Platt Scaling) cho UI |
| **PAD / Liveness** | 1 model `MiniFASNetV2 (2.7)` trên PyTorch, ngưỡng cứng `0.108` | Ngưỡng quá lỏng (10.8%), image Docker nặng vì kéo cả PyTorch, chưa chống replay ở active liveness | **Multi-scale ONNX Ensemble** (`2.7` + `4.0`, bỏ PyTorch) + **Server Signed Flash-Order Nonce (`RB`/`BR`)** |
| **Vector Search (1:N)** | `real[]` + `array_to_json` → vòng `for` Java $O(N \cdot d)$ | Không mở rộng được lên $10^4 - 10^5$ sinh viên | **`pgvector` + HNSW Index** $O(\log N)$ trực tiếp trong PostgreSQL (`mem_limit: 1024m`) |
| **Inference Concurrency** | Global `threading.Lock()` bọc TFLite & MediaPipe | Request đồng thời xếp hàng tuần tự (`concurrency = 1`) | **ONNX Runtime concurrent session** + **INT8 Static Quantization** + Benchmark P50/P95/P99 thật |
| **Benchmark (`ai/benchmark.py`)** | Chạy trên ảnh nhiễu ngẫu nhiên (`NO_FACE`) | Không đo được đường chạy nhận diện thật và chưa có ROC/EER/APCER | **Ablation 3 bậc** ngay ở AI-1 + **Evaluation Suite `ai/eval/` 2 Track** ở AI-2 (Track A công khai + Track B nội bộ) |

### Sơ đồ Kiến trúc Đích (End-to-End Biometric Pipeline)

```mermaid
flowchart LR
    U["Browser / Mobile\n(Camera + Flash Challenge)"] -->|HTTPS + Challenge Nonce| N["Nginx Proxy"]
    N --> J["Java 25 Spring Boot 4\n(Auth, Advisory Lock, Nonce Verify)"]
    J <-->|HNSW O(log N) 512-D| PG["PostgreSQL 17 + pgvector\n(student_face_embedding)"]
    J -->|HTTP Internal| AI["FastAPI AI Service\n(Unified ONNX Runtime, No PyTorch)"]
    subgraph AI_PIPE["Biometric Inference Pipeline (ai/)"]
        D["1. MediaPipe 478 Landmarks"] --> Q["2. FQA Gate\n(Blur + solvePnP Pose + IOD)"]
        Q --> A["3. 5-Point Umeyama Warp\n(112x112)"]
        Q --> P["4. Multi-scale PAD ONNX\n(2.7x + 4.0x Ensemble)"]
        A --> E["5. ArcFace 512-D ONNX\n(FP32 / INT8)"]
        E --> C["6. Platt Calibration\n(raw_cosine + confidence)"]
    end
    AI --- AI_PIPE
```

---

## 2. Chi tiết Kế hoạch Triển khai 4 Chặng (Đã hiệu chỉnh thực tế)

---

### CHẶNG AI-1 — Độ chính xác Cốt lõi & Ablation Thực nghiệm (`69%` Impostor Overlap)

**Mục tiêu:** Giải quyết triệt để lỗi nhận diện `69%` giữa 2 người hoàn toàn khác nhau, ngăn chặn việc `DUPLICATE_ENROLL_THRESHOLD` khóa oan sinh viên, chứng minh độ lợi từng thành phần qua **Ablation 3 bậc**, đồng thời giữ nguyên 100% tương thích upload ảnh hồ sơ & CI.

#### Danh sách hạng mục kỹ thuật

| Ticket | Mô tả chi tiết | File tạo mới / chỉnh sửa |
|---|---|---|
| **AI-1.1** | **5-Point Umeyama Face Alignment:** Trích 5 mốc chuẩn từ 478 landmarks MediaPipe (`left_eye`, `right_eye`, `nose_tip`, `mouth_left`, `mouth_right`), tính ma trận Similarity Transform (`cv2.estimateAffinePartial2D`), warp ảnh mặt về `112×112` chuẩn InsightFace ArcFace. | `ai/alignment.py`, `ai/tests/test_alignment.py` |
| **AI-1.2** | **Face Quality Gate (FQA) với biên mềm / cứng rõ ràng:** Tính `blur_score` (Laplacian variance trên crop chuẩn hóa `112×112`), `yaw/pitch/roll` (`cv2.solvePnP` 6 điểm), `brightness` (YCrCb), `iod_px`. Mã lỗi: `FACE_BLURRY`, `FACE_POSE_EXTREME`, `FACE_POOR_LIGHTING`, `FACE_TOO_SMALL`. **Quy tắc boundary:** Endpoint quản trị tải ảnh hồ sơ (`POST /students/{id}/photo`) vẫn lưu ảnh (`200 OK`, `face_enrolled=false` + `face_warning` chi tiết để không gãy E2E `ic_app_logo.png`), còn các luồng sinh trắc (`/student/face`, `/attendance/verify`, `/attendance/identify`, `/checkin/qr`) chặn cứng `422`. | `ai/quality.py`, `ai/tests/test_quality.py` |
| **AI-1.3** | **ArcFace 512-D ONNX & Quản lý Weights có Bản quyền rõ ràng:** Tích hợp `onnxruntime` + `w600k_mbf.onnx` tải qua `ai/scripts/download_models.py` (khóa checksum SHA-256, không commit file `.onnx` vào Git). Ghi rõ giấy phép **Non-Commercial Research** của InsightFace `w600k_mbf` và phương án thay thế thương mại mở **OpenCV SFace (`Apache-2.0`)** trong `ai/models/MODEL_CARD.md`. Hỗ trợ `IRIAEGIS_EMBED_BACKEND` (`arcface-onnx` mặc định / `mobilefacenet-tflite` rollback). | `ai/scripts/download_models.py`, `ai/models/MODEL_CARD.md`, `ai/pipeline.py`, `ai/main.py`, `ai/requirements*.txt`, `ai/Dockerfile`, `.gitignore`, `.graphifyignore` |
| **AI-1.4** | **Ablation 3 bậc & Score Calibration (`Platt Scaling`):** Tạo script `ai/eval/ablation_ai1.py` chạy đối chứng 3 cấu hình: **(0)** `MobileFaceNet 192-D` cắt bbox thô → **(1)** `MobileFaceNet 192-D + Umeyama 5-pt` → **(2)** `ArcFace 512-D + Umeyama 5-pt + FQA`. Từ số đo thực tế mới chốt ngưỡng trong `BiometricMath.java` và tham số Platt `calibration.py` (trả cả `raw_cosine` lẫn `calibrated_confidence`, không đoán mò). | `ai/eval/ablation_ai1.py`, `ai/calibration.py`, `ai/tests/test_calibration.py` |
| **AI-1.5** | **Migration DB `V14`, Java Backend & CI Smoke Guard:** Mở rộng schema hỗ trợ đa phiên bản `IN (192, 512)`, thêm `quality_score`, `quality_meta jsonb` (`student_face_embedding`) và `face_confidence real` (`checkin_history`). Cập nhật `BiometricMath.java` chọn profile ngưỡng/Platt theo `modelVersion`. Cập nhật `.github/workflows/docker-smoke.yml` kiểm tra `"arcface-w600k-mbf-512d"`. | `V14__upgrade_embeddings_to_512d.sql`, `BiometricMath.java`, `AiClient.java`, `HttpAiClient.java`, `BiometricVerification.java`, `Attendance.java`, `.github/workflows/docker-smoke.yml` |
| **AI-1.6** | **Cập nhật UI thông báo chất lượng & độ tin cậy:** Hiển thị `face_confidence ?? face_similarity` trên màn xác nhận 1:1, Kiosk 1:N và QR Check-in; giữ nguyên cảnh báo khi sinh viên cần đăng ký lại mẫu đời cũ. | `ServerAttendancePage.jsx`, `ClassroomSessionPanel.jsx`, `PublicCheckinPage.jsx` |

#### Hợp đồng SQL Migration `V14__upgrade_embeddings_to_512d.sql`
```sql
DO $$
DECLARE c_name text;
BEGIN
    SELECT conname INTO c_name
    FROM pg_constraint
    WHERE conrelid = 'student_face_embedding'::regclass AND contype = 'c';
    IF c_name IS NOT NULL THEN
        EXECUTE format('ALTER TABLE student_face_embedding DROP CONSTRAINT %I', c_name);
    END IF;
END $$;

ALTER TABLE student_face_embedding
    ADD CONSTRAINT student_face_embedding_dim_check CHECK (cardinality(embedding) IN (192, 512)),
    ADD COLUMN IF NOT EXISTS quality_score real,
    ADD COLUMN IF NOT EXISTS quality_meta jsonb;

DO $$
DECLARE c_name text;
BEGIN
    SELECT conname INTO c_name
    FROM pg_constraint
    WHERE conrelid = 'checkin_history'::regclass AND contype = 'c'
      AND pg_get_constraintdef(oid) LIKE '%probe_embedding%';
    IF c_name IS NOT NULL THEN
        EXECUTE format('ALTER TABLE checkin_history DROP CONSTRAINT %I', c_name);
    END IF;
END $$;

ALTER TABLE checkin_history
    ADD CONSTRAINT checkin_history_probe_dim_check CHECK (probe_embedding IS NULL OR cardinality(probe_embedding) IN (192, 512)),
    ADD COLUMN IF NOT EXISTS face_confidence real;
```

#### Tiêu chí nghiệm thu Chặng AI-1
1. Ablation 3 bậc chạy thành công: **mặt người dùng vs Donald Trump** giảm từ `~0.69` xuống **`< 0.20`** (`calibrated_confidence < 5%`).
2. Ảnh làm mờ hoặc quay nghiêng quá ngưỡng bị FQA từ chối đúng mã lỗi `FACE_BLURRY` / `FACE_POSE_EXTREME`; upload ảnh không phải mặt qua endpoint hồ sơ vẫn trả `200` (`face_enrolled: false`, giữ E2E `ic_app_logo.png` xanh).
3. Toàn bộ `pytest` + Java tests + JS unit tests + Docker Compose 4/4 E2E PASS + `.github/workflows/docker-smoke.yml` đồng bộ.

---

### CHẶNG AI-2 — Bộ Đánh giá Sinh trắc học 2 Track (`ai/eval/`) — Số liệu Thật cho CV

**Mục tiêu:** Tách rõ đánh giá quy mô lớn trên benchmark chuẩn công khai và đánh giá trên thiết bị thực tế của IriAegis (tránh tự thu ít mẫu mà báo `FAR = 1e-4` thiếu cơ sở thống kê).

| Ticket | Mô tả chi tiết | Đầu ra cụ thể |
|---|---|---|
| **AI-2.1** | **Dataset Schema & Subject-Disjoint Splitter:** Đọc manifest CSV chuẩn hóa (`person_id, session_id, device, lighting, label, pai_type, path`), tách split Calibration (70%) / Test (30%) theo `person_id` (chống Data Leakage bằng unit test). | `ai/eval/dataset.py`, `ai/tests/test_eval_split.py` |
| **AI-2.2** | **Track A — Benchmark Công khai (LFW & Optional SFace Apache-2.0):** Script tải tự động tập LFW ngoài Git, chạy `Verification (1:1)` (6.000+ cặp: EER, ROC/DET, `TAR @ FAR = 1e-3 / 1e-4`) và `Identification (1:N)` (`Rank-1`, `FNIR @ FPIR = 1e-2` ở $N=10..500$). So sánh A/B: `Baseline 192-D` vs `ArcFace w600k_mbf 512-D` vs `OpenCV SFace (Apache-2.0)`. | `ai/eval/eval_verification.py`, `ai/eval/eval_identification.py`, biểu đồ ROC/DET |
| **AI-2.3** | **Track B — Tập Thực tế IriAegis & ISO/IEC 30107-3 PAD:** Đánh giá trên 5–15 người thật (webcam laptop + Safari iPhone thật + mẫu tấn công `print` / `screen_replay`), tính `APCER`, `BPCER`, `ACER` kèm **95% Bootstrap CI theo `person_id`** và tinh chỉnh lại hệ số `ai/models/calibration.json`. | `ai/eval/eval_pad.py`, `docs/engineering/eval-report.md` |

---

### CHẶNG AI-3 — Multi-scale ONNX PAD + Signed Flash-Order Challenge Nonce

**Mục tiêu:** Gỡ hoàn toàn PyTorch khỏi container AI (~700 MB+), vá lỗ hổng Replay Attack ở lớp liveness mà **không phá vỡ** chuỗi hành động nhóm 4 (`FullLivenessCamera.jsx` & 70+ tests).

| Ticket | Mô tả chi tiết | Ghi chú kiến trúc |
|---|---|---|
| **AI-3.1** | **Export `MiniFASNetV2 (2.7)` & `MiniFASNetV1SE (4.0)` sang ONNX + Gỡ PyTorch:** Kiểm chứng độ lệch PyTorch vs ONNX (`max_abs_diff < 1e-5`), hợp nhất ensemble 2 scale trong `ai/pad.py`, xóa `torch` khỏi `ai/requirements-runtime.txt` và `ai/Dockerfile`. | Giữ nguyên ngưỡng tương thích hoặc nâng từ số đo Chặng AI-2 |
| **AI-3.2** | **Server-Issued Signed Flash-Order Challenge (`RB` / `BR`):** Server phát challenge nonce có chữ ký HMAC/DB (TTL 60s, dùng 1 lần, chỉ định thứ tự flash ngẫu nhiên `RED→BLUE` hoặc `BLUE→RED`) dùng chung cho **1:1, Tự đăng ký mặt và QR check-in**. `FullLivenessCamera.jsx` giữ nguyên state machine chớp mắt + quay đầu nhóm 4, chỉ đọc `flashOrder` từ challenge của server! | Tương thích 100% với `LIVENESS.md` và bộ test liveness hiện tại (`web_liveness.serverBound = true`) |
| **AI-3.3** | *(Optional Stretch Goal)* **Multi-sample Enrollment (3 góc nhìn → Centroid $L_2$):** Chỉ triển khai nếu số đo Track B sau AI-2 cho thấy `FNMR` cùng người vẫn cao khi góc nghiêng thay đổi. | Không làm phức tạp UX khi chưa cần thiết |

---

### CHẶNG AI-4 — Computer Science & ML Systems (`pgvector` HNSW + Concurrency + INT8 Quantization)

**Mục tiêu:** Chuyển 1:N từ $O(N\cdot d)$ sang $O(\log N)$ trên `pgvector` HNSW, gỡ global inference lock, lượng tử hóa INT8, và đồng bộ cấu hình Docker + CI để chạy ổn định trên cả GitHub Actions lẫn máy local.

| Ticket | Mô tả chi tiết | Điểm kiểm soát hạ tầng bắt buộc |
|---|---|---|
| **AI-4.1** | **`pgvector` HNSW Index ($O(\log N)$):** Tạo migration `V16__pgvector_hnsw_index.sql` (`CREATE EXTENSION IF NOT EXISTS vector`, cột `embedding_vec vector(512)`, chỉ mục HNSW `vector_cosine_ops` với `m = 16, ef_construction = 64`), viết lại truy vấn `ORDER BY embedding_vec <=> :probe::vector LIMIT 2` trong `BiometricVerification.java`. | Đổi đồng bộ image Postgres sang `pgvector/pgvector:pg17` trong **cả `infra/compose.yaml` lẫn `.github/workflows/java-integration.yml`**; tăng **`db mem_limit: 1024m`** trong `compose.yaml` tránh `OOMKilled` ở 100K vector. |
| **AI-4.2** | **Benchmark Vector Search ($N = 10^2, 10^4, 10^5$):** Đo Latency P50/P95 & Recall@10 giữa Java Linear Scan, SQL Exact `<=>` và `pgvector` HNSW (`ef_search = 32, 64, 128`). | Xuất số liệu vào `docs/engineering/systems-benchmark.md` |
| **AI-4.3** | **Gỡ Global Lock & Concurrent ORT Session:** Bỏ `self._tflite_lock`, cấu hình `onnxruntime.SessionOptions` (`intra_op_num_threads=2`, `inter_op_num_threads=1`) + pool MediaPipe theo worker. | Bật đa luồng C++ thực sự khi có nhiều request QR cùng lúc |
| **AI-4.4** | **INT8 Static Quantization & Real-Face Benchmark (`ai/benchmark.py`):** Sửa lỗi `ai/benchmark.py` dùng ảnh nhiễu `NO_FACE` sang dùng **ảnh mặt thật có 478 landmarks**, chạy load test concurrency `1, 4, 8, 16` đo P50/P95/P99, RPS, RAM cho FP32 vs INT8, và xác minh lại $\Delta\text{EER} \le 0.3\%$ trên Chặng AI-2. | Báo cáo đầy đủ trong `docs/engineering/systems-benchmark.md` |

---

## 3. Ánh xạ Thành quả → CV / Portfolio (Chỉ điền số đo thật sau mỗi chặng)

| Sau khi xong | Dòng mô tả kỹ thuật sẵn sàng ghi vào CV |
|---|---|
| **Chặng AI-1 + AI-2** | *"Re-architected biometric verification from unaligned 192-D MobileFaceNet to 5-point Umeyama alignment + 512-D ArcFace ONNX with FQA (Laplacian blur + `solvePnP` 3D head pose) and Platt calibration; eliminated cross-identity collapse (`0.69` → `-0.06` impostor cosine) and improved LFW 6,000-pair verification to `99.20%` TAR@FAR=1e-3 (EER `19.96%` → `0.43%`, N=500 open-set Rank-1 `28.8%` → `99.5%`, Platt ECE `0.197` → `0.006`)."* |
| **Chặng AI-3** | *"Hardened presentation attack detection by exporting a multi-scale MiniFASNet ONNX ensemble (`2.7x` + `4.0x`, `max_prob_abs_diff <= 4.17e-7`, cutting runtime `iriaegis-ai` Docker image from `2.57 GB` to `1.63 GB` / `-36.6%` by removing PyTorch) and halving local bonafide inference latency (`p50 32.06 ms → 16.45 ms`); bound browser blink/turn/flash liveness to single-use HMAC-SHA256 server flash-order challenges (`RB`/`BR`) with configurable strict enforcement (`iriaegis.biometrics.require-liveness-challenge`) across 1:1, 1:N, self-enroll, and QR endpoints (Flyway `V15`)."* |
| **Chặng AI-4** | *"Scaled 1:N biometric matching from O(N·d) JVM linear scan to O(log N) PostgreSQL `pgvector` (`0.8.7-pg17`) HNSW (`vector_cosine_ops`, `m=16, ef_construction=64`, `iterative_scan=relaxed_order`), cutting 100K-vector 1:N P50 query latency 27.5× (`270.59 ms → 9.82 ms`, `1.25 ms` / `Recall@10 = 1.000` @ N=100); replaced global MediaPipe lock with a bounded `FaceLandmarker` pool (`+30.7%` throughput `82.8 → 108.2 RPS` and `-31.6%` P50 latency @ 16× concurrency), and benchmarked static INT8 QDQ quantization (`12.99 → 3.36 MB`, `-0.067%` LFW EER delta, documenting QDQ CPU latency trade-off vs FP32)."* |
