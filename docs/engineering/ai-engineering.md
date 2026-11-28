# Kế hoạch Kỹ thuật Chi tiết — Nâng cấp AI Engineering & Computer Science (IriAegis)

> **Tài liệu song hành:** Đọc [Sổ tay kiến thức AI & CS](ai-cs-study-guide.md) để nắm sâu nền tảng toán học, thuật toán và câu hỏi phỏng vấn cho từng hạng mục dưới đây.

---

## 1. Hiện trạng Baseline vs Kiến trúc Đích

### Những hạn chế đã đo được ở Baseline hiện tại (`feat/java-foundation` @ `f97d093`)

| Thành phần | Hiện trạng Baseline | Hạn chế thực tế đã xác nhận | Kiến trúc Đích (Sau AI-1 → AI-4) |
|---|---|---|---|
| **Face Alignment** | Cắt bounding box thô từ min/max 478 landmarks (`ai/pipeline.py:150`) | Méo tỷ lệ, lệch góc nghiêng đầu → giảm độ phân tách danh tính | **5-Point Umeyama Similarity Transform** warp chuẩn `112×112` |
| **Embedding Model** | `mobile_face_net.tflite` (**192-D**, 5.2 MB) | Anisotropy nặng: mặt người dùng vs Donald Trump ra **`0.69`**, đụng ngưỡng `DUPLICATE_ENROLL_THRESHOLD = 0.65` trong `BiometricMath.java`! | **ArcFace 512-D ONNX** (`w600k_mbf` hoặc `w600k_r50`) chạy trên ONNX Runtime |
| **Quality Gate (FQA)** | Chỉ kiểm tra `min(w, h) >= 48px` | Cho phép đăng ký ảnh mờ, quay nghiêng $40^\circ$, ngược sáng | Kiểm tra **Blur (Laplacian)** + **Head Pose (`solvePnP` Yaw/Pitch/Roll)** + **Brightness** + **IOD** |
| **Score Display** | In thô `Math.round(cosine * 100)%` | Sai bản chất thống kê, dễ gây hiểu nhầm cho giảng viên | Lưu `raw_cosine` trong DB, trả thêm **`calibrated_confidence`** (Platt Scaling) cho UI |
| **PAD / Liveness** | 1 model `MiniFASNetV2 (2.7)` trên PyTorch, ngưỡng cứng `0.108` | Ngưỡng quá lỏng (10.8%), image Docker nặng vì kéo cả PyTorch, chưa chống replay ở active liveness | **Multi-scale ONNX Ensemble** (`2.7` + `4.0`, bỏ PyTorch) + **Server Challenge Nonce** (TTL 30s) |
| **Vector Search (1:N)** | `real[]` + `array_to_json` → vòng `for` Java $O(N \cdot d)$ | Không mở rộng được lên $10^4 - 10^5$ sinh viên | **`pgvector` + HNSW Index** $O(\log N)$ trực tiếp trong PostgreSQL |
| **Inference Concurrency** | Global `threading.Lock()` bọc TFLite & MediaPipe | Request đồng thời xếp hàng tuần tự (`concurrency = 1`) | **ONNX Runtime concurrent session** + **INT8 Static Quantization** + Benchmark P50/P95/P99 thật |
| **Benchmark (`ai/benchmark.py`)** | Chạy trên ảnh nhiễu ngẫu nhiên (`NO_FACE`) | Không đo được đường chạy nhận diện thật và chưa có ROC/EER/APCER | Bộ **Evaluation Suite `ai/eval/`** tái lập (subject-disjoint, ROC/DET, EER, TAR@FAR, ISO 30107-3) |

### Sơ đồ Kiến trúc Đích (End-to-End Biometric Pipeline)

```mermaid
flowchart LR
    U["Browser / Mobile\n(Camera + Active Challenge)"] -->|HTTPS + Challenge Proof| N["Nginx Proxy"]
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

## 2. Chi tiết Kế hoạch Triển khai 4 Chặng (Implementation Blueprint)

---

### CHẶNG AI-1 — Sửa dứt điểm Impostor Overlap (`69%`): Alignment + ArcFace 512-D + Quality Gate + Calibration

**Mục tiêu:** Giải quyết triệt để lỗi nhận diện `69%` giữa 2 người hoàn toàn khác nhau, ngăn chặn việc `DUPLICATE_ENROLL_THRESHOLD` khóa oan sinh viên, và chuẩn hóa pipeline đầu vào.

#### Danh sách hạng mục kỹ thuật

| Ticket | Mô tả chi tiết | File tạo mới / chỉnh sửa |
|---|---|---|
| **AI-1.1** | **Cài đặt 5-Point Umeyama Face Alignment:** Trích 5 mốc chuẩn từ 478 landmarks MediaPipe (`left_eye`, `right_eye`, `nose_tip`, `mouth_left`, `mouth_right`), tính ma trận Similarity Transform (`cv2.estimateAffinePartial2D`), warp ảnh mặt về `112×112` RGB chuẩn hóa `(x - 127.5) / 127.5` theo đúng chuẩn InsightFace ArcFace. | Tạo `ai/alignment.py`, unit test `ai/tests/test_alignment.py` |
| **AI-1.2** | **Cài đặt Face Quality Gate (FQA):** Viết hàm đánh giá chất lượng trước khi trích embedding: (1) `blur_score` (Laplacian variance trên vùng mặt chuẩn hóa `112×112`), (2) `yaw/pitch/roll` từ `cv2.solvePnP` 6 điểm 3D, (3) `brightness` (trung bình kênh Y trong YCrCb), (4) `iod_px` (khoảng cách 2 đồng tử). Hỗ trợ 2 profile ngưỡng: `mode="enroll"` (chặt) và `mode="verify"` (linh hoạt hơn). Trả mã lỗi rõ ràng: `FACE_BLURRY`, `FACE_POSE_EXTREME`, `FACE_POOR_LIGHTING`, `FACE_TOO_SMALL`. | Tạo `ai/quality.py`, unit test `ai/tests/test_quality.py` |
| **AI-1.3** | **Nâng cấp Embedding Encoder sang ArcFace 512-D ONNX:** Tích hợp `onnxruntime` + model ArcFace 512-D (`w600k_mbf.onnx` ~13 MB hoặc `w600k_r50.onnx` ~166 MB — chọn bản nhẹ `w600k_mbf` làm mặc định CPU, cho phép đổi qua env `IRIAEGIS_EMBED_MODEL` để so sánh A/B ở Chặng AI-2). Ghi rõ giấy phép nguồn model & SHA-256 trong `ai/models/MODEL_CARD.md`. | Sửa `ai/pipeline.py`, `ai/main.py`, `ai/requirements-runtime.txt`, `ai/Dockerfile`; tạo `ai/models/MODEL_CARD.md` |
| **AI-1.4** | **Score Calibration Layer:** Thêm module hiệu chỉnh điểm `ai/calibration.py` (Platt scaling $\sigma(as + b)$) với tham số mặc định theo từng `model_version` (và cho phép cập nhật bằng file `calibration.json` xuất từ Chặng AI-2). | Tạo `ai/calibration.py`; cập nhật response `/api/v1/embed` & `/api/v1/verify-liveness-and-embed` |
| **AI-1.5** | **Migration DB & Backend Java cho vector 512-D đa phiên bản:** Mở rộng schema để hỗ trợ chuyển đổi an toàn từ `192-D` sang `512-D` mà **không làm mất lịch sử check-in cũ**, thêm cột `quality_metrics jsonb`, cập nhật `BiometricMath.java` theo ngưỡng cấu hình động theo `model_version`, và lọc so sánh đúng `model_version` (không bao giờ lấy vector 192-D so với 512-D!). | Tạo `backend/src/main/resources/db/migration/V14__upgrade_embeddings_to_512d.sql`; sửa `BiometricMath.java`, `AiClient.java`, `HttpAiClient.java`, `BiometricVerification.java` |
| **AI-1.6** | **Cập nhật UI thông báo chất lượng & độ tin cậy:** Hiển thị thông báo tiếng Việt thân thiện khi ảnh bị FQA từ chối (*"Ảnh hơi mờ, giữ chắc máy"* / *"Hãy nhìn thẳng vào camera"*), hiển thị cảnh báo nếu sinh viên có mẫu đời cũ `mobilefacenet-192d-v1` cần đăng ký lại, và hiển thị `calibrated_confidence` (kèm `raw_cosine` trong chế độ diagnostics). | Sửa `src/server/attendance/ServerAttendancePage.jsx`, `src/server/catalog/StudentPhotoDialog.jsx`, `src/student/StudentPortal.jsx`, `src/student/PublicCheckinPage.jsx` |

#### Hợp đồng SQL Migration `V14__upgrade_embeddings_to_512d.sql`
```sql
-- Cho phép cả 192-D (legacy) và 512-D (ArcFace ONNX) trong giai đoạn chuyển đổi an toàn
ALTER TABLE student_face_embedding
    DROP CONSTRAINT IF EXISTS student_face_embedding_embedding_check,
    ADD CONSTRAINT student_face_embedding_dim_check
        CHECK (cardinality(embedding) IN (192, 512)),
    ADD COLUMN IF NOT EXISTS quality_score real,
    ADD COLUMN IF NOT EXISTS quality_meta jsonb;

ALTER TABLE checkin_history
    DROP CONSTRAINT IF EXISTS checkin_history_probe_embedding_check,
    ADD CONSTRAINT checkin_history_probe_dim_check
        CHECK (probe_embedding IS NULL OR cardinality(probe_embedding) IN (192, 512)),
    ADD COLUMN IF NOT EXISTS face_confidence real;
```

#### Chiến lược Migration & Rollback an toàn (Chuẩn Production)
- **Không xóa trắng bảng `checkin_history`:** Bản ghi lịch sử cũ vẫn giữ `model_version = 'mobilefacenet-192d-v1'`.
- **Re-enroll tự động từ ảnh gốc đã lưu (Backfill Job / CLI):** Vì `student_photo` vẫn lưu ảnh chân dung của các sinh viên đã tải lên, viết 1 endpoint quản trị hoặc script re-embed lại toàn bộ sinh viên từ `student_photo` sang `arcface-w600k-mbf-512d` (chỉ những ảnh không qua FQA mới đánh dấu yêu cầu chụp lại).
- **Rollback:** Chỉ cần đổi env `IRIAEGIS_EMBED_MODEL_VERSION` quay về `mobilefacenet-192d-v1` nếu phát hiện lỗi runtime.

#### Tiêu chí nghiệm thu Chặng AI-1
1. Test thực tế trên chính bộ ảnh của bạn: **mặt bạn vs Donald Trump** giảm từ `raw_cosine = 0.69` xuống **`< 0.20`** (`calibrated_confidence < 5%`), và đăng ký mặt bạn cho SV mới **không còn bị `DUPLICATE_FACE` với Trump**.
2. Mặt bạn (ảnh thẻ vs webcam) cho `raw_cosine >= 0.45` (`calibrated_confidence >= 90%`).
3. Ảnh làm mờ nhân tạo (Gaussian blur) hoặc quay ngang $> 30^\circ$ bị FQA từ chối đúng mã lỗi `FACE_BLURRY` / `FACE_POSE_EXTREME`.
4. Toàn bộ `pytest` + `27+` Java tests + `75+` JS unit tests + `4/4` Docker E2E PASS.

---

### CHẶNG AI-2 — Bộ Đánh giá Sinh trắc học Chuẩn Khoa học (`ai/eval/`) — Tạo Số liệu Thật cho CV

**Mục tiêu:** Biến IriAegis từ một "app có gọi model" thành một **nghiên cứu ứng dụng có bằng chứng định lượng tái lập được**, so sánh A/B trực tiếp **Baseline (`mobilefacenet-192d`, no alignment)** vs **Upgraded (`arcface-512d + Umeyama alignment + FQA`)**.

#### Danh sách hạng mục kỹ thuật

| Ticket | Mô tả chi tiết | Đầu ra cụ thể |
|---|---|---|
| **AI-2.1** | **Chuẩn hóa Dataset Schema & Subject-Disjoint Splitter:** Tạo `ai/eval/dataset.py` đọc manifest CSV đã khử định danh (`person_id, session_id, device, lighting, label, pai_type, path`). Tự động chia split theo `person_id` (70% Calibration / 30% Hold-out Test) với seed cố định, tự động từ chối nếu phát hiện cùng `person_id` xuất hiện ở 2 split (chống Data Leakage bằng unit test!). Hỗ trợ chạy cả trên tập mở hợp lệ (ví dụ LFW pairs cho Verification) lẫn tập nội bộ tự thu (laptop + iPhone Safari cho PAD & cross-session). | `ai/eval/dataset.py`, `ai/eval/README.md`, `ai/tests/test_eval_split.py` |
| **AI-2.2** | **Verification (1:1) & Calibration Evaluator:** Tạo `ai/eval/eval_verification.py`: sinh toàn bộ cặp Genuine (cross-session) và Impostor, tính `FMR`, `FNMR`, `EER`, `TAR @ FAR = 1e-2 / 1e-3 / 1e-4`, tính **95% Bootstrap CI theo `person_id`** (1.000 lần resample), fit tham số Platt Scaling `(a, b)` trên tập Calibration và xuất `ai/models/calibration.json`. | `ai/eval/eval_verification.py`, biểu đồ PNG/SVG: `genuine_impostor_hist.png`, `roc_det_comparison.png` |
| **AI-2.3** | **Identification (1:N) & Dynamic Threshold Simulator:** Tạo `ai/eval/eval_identification.py`: đo `Rank-1 Accuracy`, `FNIR @ FPIR = 1e-2` theo các cỡ lớp $N = 10, 50, 100, 500$, kiểm chứng thực nghiệm công thức Union Bound và độ lợi của `MIN_IDENTIFY_MARGIN`. | `ai/eval/eval_identification.py`, bảng ngưỡng khuyến nghị theo sĩ số lớp |
| **AI-2.4** | **PAD Evaluator chuẩn ISO/IEC 30107-3 & Báo cáo tự động:** Tạo `ai/eval/eval_pad.py`: tính `APCER` tách riêng từng loại tấn công (`print`, `screen_replay`, `cutout`), `BPCER`, `ACER`, vẽ đồ thị PAD trade-off, và xuất báo cáo Markdown/JSON tự động kèm Git SHA + SHA-256 weights. | `ai/eval/eval_pad.py`, `docs/engineering/eval-report.md` |

#### Tiêu chí nghiệm thu Chặng AI-2
- Chạy 1 lệnh duy nhất `python -m ai.eval.run_all --manifest ...` sinh ra bảng so sánh A/B có **đầy đủ số liệu trước/sau** (`Baseline 192-D` vs `ArcFace 512-D + Alignment`), kèm biểu đồ trực quan lưu trong `docs/engineering/eval-assets/`.
- Không có bất kỳ số liệu "ước chừng" hay hardcode nào; mọi chỉ số đều truy vết ngược được về Git SHA + model checksum.

---

### CHẶNG AI-3 — Chống giả mạo Đa tầng (Multi-scale ONNX PAD + Server Challenge Nonce + Multi-sample Enrollment)

**Mục tiêu:** Loại bỏ hoàn toàn PyTorch khỏi container AI (nhẹ hơn, nhanh hơn), bịt lỗ hổng Replay Attack ở Active Liveness, và giảm tỷ lệ từ chối nhầm (FRR) khi ánh sáng/góc mặt thay đổi.

#### Danh sách hạng mục kỹ thuật

| Ticket | Mô tả chi tiết | File tạo mới / chỉnh sửa |
|---|---|---|
| **AI-3.1** | **Export `MiniFASNetV2 (2.7)` & `MiniFASNetV1SE (4.0)` sang ONNX + Multi-scale Fusion:** Viết script export `ai/tools/export_pad_onnx.py` kiểm chứng sai số đầu ra giữa PyTorch và ONNX (`max_abs_diff < 1e-5`). Chạy gộp 2 scale (`2.7x` + `4.0x`) trên ONNX Runtime, **gỡ `torch` khỏi `ai/requirements-runtime.txt` và `ai/Dockerfile`**. | `ai/tools/export_pad_onnx.py`, `ai/pad.py`, `ai/Dockerfile`, `ai/requirements-runtime.txt` |
| **AI-3.2** | **Server-Issued Cryptographic Challenge Nonce (Chống Replay Attack):** Thêm migration `V15__liveness_challenges.sql` lưu `challenge_action` (ngẫu nhiên: `BLINK`, `TURN_LEFT`, `TURN_RIGHT`), `challenge_nonce`, `expires_at` (TTL 30s) gắn với `attendance_verification_session`. Frontend (`FullLivenessCamera.jsx`) thực hiện đúng hành động server yêu cầu và gửi bằng chứng cùng ảnh capture; Java backend kiểm tra khớp hành động + chưa hết hạn + chưa tiêu thụ (`FOR UPDATE`). | `V15__liveness_challenges.sql`, `BiometricVerification.java`, `BiometricAttendanceController.java`, `src/liveness/*` |
| **AI-3.3** | **Multi-Sample Enrollment (3 góc nhìn → Centroid Embedding):** Cho phép sinh viên hoặc giảng viên chụp 3 ảnh liên tiếp (thẳng / hơi trái / hơi phải), tính trung bình vector rồi chuẩn hóa $L_2$: $\bar{e} = \frac{e_1 + e_2 + e_3}{\|e_1 + e_2 + e_3\|_2}$. Kiểm tra nhất quán nội bộ (3 ảnh phải có cặp cosine lẫn nhau $\ge 0.50$, tránh người này xen vào lúc người kia đang chụp!). | `ai/pipeline.py` (`/api/v1/embed-multi`), `BiometricVerification.java`, `StudentPhotoDialog.jsx`, `StudentPortal.jsx` |
| **AI-3.4** | **Tái kiểm định ISO/IEC 30107-3:** Chạy lại `ai/eval/eval_pad.py` so sánh `Single-scale MiniFASNetV2 (0.108)` vs `Multi-scale ONNX Ensemble + Calibrated Threshold`. | Cập nhật `docs/engineering/eval-report.md` |

#### Tiêu chí nghiệm thu Chặng AI-3
- Kích thước Docker image `iriaegis-ai` giảm mạnh (bỏ hoàn toàn PyTorch ~700 MB+); dung lượng RAM khởi động giảm rõ rệt.
- `ACER` giảm so với baseline trên cùng tập test PAD; test tích hợp Java chứng minh gửi lại payload của challenge cũ hoặc sai hành động bị từ chối `409 CHALLENGE_EXPIRED` / `422 CHALLENGE_MISMATCH`.

---

### CHẶNG AI-4 — Computer Science & ML Systems (`pgvector` HNSW + Concurrency + INT8 Quantization)

**Mục tiêu:** Giải quyết nút cổ chai mở rộng $O(N\cdot d) \to O(\log N)$, loại bỏ global lock, lượng tử hóa INT8, và tạo bảng **Systems Benchmark** đủ sức thuyết phục phỏng vấn Backend/ML Systems.

#### Danh sách hạng mục kỹ thuật

| Ticket | Mô tả chi tiết | File tạo mới / chỉnh sửa |
|---|---|---|
| **AI-4.1** | **Nâng cấp PostgreSQL sang `pgvector` + HNSW Index:** Đổi image DB trong `infra/compose.yaml` sang `pgvector/pgvector:pg17`. Tạo migration `V16__pgvector_hnsw_index.sql` bật `CREATE EXTENSION IF NOT EXISTS vector`, thêm cột `embedding_vec vector(512)` (đồng bộ từ `embedding`), tạo chỉ mục `USING hnsw (embedding_vec vector_cosine_ops) WITH (m = 16, ef_construction = 64)`. Viết lại truy vấn Kiosk 1:N & duplicate-check trong `BiometricVerification.java` dùng `ORDER BY embedding_vec <=> :probe::vector LIMIT 2` ngay trong SQL! | `infra/compose.yaml`, `V16__pgvector_hnsw_index.sql`, `BiometricVerification.java`, `BiometricApiTest.java` |
| **AI-4.2** | **Benchmark Vector Search ($N = 10^2, 10^4, 10^5$):** Viết script `backend/scripts/bench_vector_search.py` sinh vector tổng hợp chuẩn hóa $L_2$ trên DB test riêng, đo thời gian truy vấn P50/P95 và Recall@10 giữa **Java Linear Scan**, **PostgreSQL Exact `<=>`**, và **`pgvector` HNSW** ở các giá trị `ef_search = 32, 64, 128`. | `scripts/bench_vector_search.py`, `docs/engineering/systems-benchmark.md` |
| **AI-4.3** | **Gỡ Global Lock & Tối ưu Concurrency trên ONNX Runtime:** Bỏ `self._tflite_lock`, cấu hình `ort.SessionOptions()` (`intra_op_num_threads=2`, `inter_op_num_threads=1`, `ORT_ENABLE_ALL`), dùng `ThreadPoolExecutor` / pool MediaPipe Landmarker theo worker để phục vụ nhiều request đồng thời thật sự. | `ai/pipeline.py`, `ai/main.py` |
| **AI-4.4** | **INT8 Static Quantization & Real-Face Load Benchmark:** Lượng tử hóa ArcFace & PAD sang INT8 bằng `onnxruntime.quantization.quantize_static` với tập ảnh mặt calibration (tránh random noise!). Viết lại `ai/benchmark.py` dùng **ảnh mặt thật có đủ 478 landmarks** và load test song song ở concurrency `1, 4, 8, 16` đo **P50/P95/P99 latency**, **RPS**, **RAM**, đồng thời xác nhận $\Delta\text{EER}$ trên Chặng AI-2 nằm trong ngưỡng cho phép ($\le 0.3\%$). | `ai/tools/quantize_int8.py`, `ai/benchmark.py`, `docs/engineering/systems-benchmark.md` |

#### Tiêu chí nghiệm thu Chặng AI-4
- Truy vấn 1:N ở $N = 100.000$ vector đạt **P95 < 15 ms** với **Recall@10 >= 99%** bằng `pgvector` HNSW.
- Khi bắn 8–16 request đồng thời vào `ai`, throughput tăng tuyến tính theo số core CPU (không bị nghẽn cổ chai bởi global lock).
- Báo cáo A/B đầy đủ (`FP32 vs INT8`, `Linear Scan vs HNSW`, `Serial vs Concurrent`) được ghi rõ trong `docs/engineering/systems-benchmark.md`.

---

## 3. Ánh xạ Thành quả → CV / Portfolio (Chỉ điền số đo thật sau mỗi chặng)

| Sau khi xong | Dòng mô tả kỹ thuật sẵn sàng ghi vào CV |
|---|---|
| **Chặng AI-1 + AI-2** | *"Re-architected face verification pipeline from unaligned 192-D MobileFaceNet to 5-point Umeyama alignment + 512-D ArcFace ONNX with FQA (Laplacian blur + `solvePnP` 3D head pose) and Platt score calibration; eliminated cross-identity cosine collapse (0.69 → <0.15) and improved TAR@FAR=1e-3 from [X]% to [Y]% (EER [A]% → [B]%) on subject-disjoint evaluation."* |
| **Chặng AI-3** | *"Hardened presentation attack detection by fusing multi-scale MiniFASNet ONNX ensemble (2.7x + 4.0x, removing PyTorch runtime) with server-issued single-use liveness challenge nonces, reducing ISO/IEC 30107-3 ACER from [A]% to [B]% and shrinking AI container image by [M] MB."* |
| **Chặng AI-4** | *"Scaled 1:N biometric identification from O(N·d) JVM linear scan to O(log N) PostgreSQL `pgvector` HNSW (P95 [T] ms @ 100K vectors, Recall@10 ≥ 99%) and applied static INT8 ONNX Runtime quantization + concurrent session execution, cutting P95 CPU inference latency by [K]% under 16× concurrent load."* |
