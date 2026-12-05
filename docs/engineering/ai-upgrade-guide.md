# Sổ tay Giải thích Nâng cấp AI & Từ điển Thuật ngữ (AI-1 → AI-4)

> Tài liệu này được viết theo ngôn ngữ dành cho **Full-Stack Developer** để bạn dễ tra cứu lại: **trước khi sửa hệ thống yếu ở đâu → đã làm gì để sửa → tốt hơn cụ thể bao nhiêu → giải nghĩa từng thuật ngữ khi cần trình bày hoặc phỏng vấn**.

## Mục lục

- [1. Tổng quan luồng hoạt động mới của hệ thống](#1-tổng-quan-luồng-hoạt-động-mới-của-hệ-thống)
- [2. Giải thích từng chặng nâng cấp (AI-1 → AI-4)](#2-giải-thích-từng-chặng-nâng-cấp-ai-1--ai-4)
  - [Chặng AI-1 — Nhìn đúng người (Alignment + FQA + ArcFace 512-D + Platt)](#chặng-ai-1--nhìn-đúng-người-alignment--fqa--arcface-512-d--platt)
  - [Chặng AI-2 — Đo kiểm khoa học thay vì đoán cảm tính](#chặng-ai-2--đo-kiểm-khoa-học-thay-vì-đoán-cảm-tính)
  - [Chặng AI-3 — Chống giả mạo 2 góc nhìn & Vé dùng 1 lần chống Replay](#chặng-ai-3--chống-giả-mạo-2-góc-nhìn--vé-dùng-1-lần-chống-replay)
  - [Chặng AI-4 — Tăng sức chịu tải: pgvector HNSW + Object Pool + INT8 Quantization](#chặng-ai-4--tăng-sức-chịu-tải-pgvector-hnsw--object-pool--int8-quantization)
- [3. Từ điển Thuật ngữ AI & Systems (Tra cứu nhanh)](#3-từ-điển-thuật-ngữ-ai--systems-tra-cứu-nhanh)
  - [Nhóm A: Nhận diện khuôn mặt (Face Recognition)](#nhóm-a-nhận-diện-khuôn-mặt-face-recognition)
  - [Nhóm B: Chỉ số đo độ chính xác sinh trắc học (Biometric Metrics)](#nhóm-b-chỉ-số-đo-độ-chính-xác-sinh-trắc-học-biometric-metrics)
  - [Nhóm C: Chống giả mạo & Bảo mật (PAD & Security)](#nhóm-c-chống-giả-mạo--bảo-mật-pad--security)
  - [Nhóm D: Tối ưu hiệu năng & Cơ sở dữ liệu vector (Systems & ML Ops)](#nhóm-d-tối-ưu-hiệu-năng--cơ-sở-dữ-liệu-vector-systems--ml-ops)
- [4. Hỏi – Đáp nhanh khi bảo vệ đồ án / phỏng vấn](#4-hỏi--đáp-nhanh-khi-bảo-vệ-đồ-án--phỏng-vấn)
- [5. Bản đồ tài liệu liên quan](#5-bản-đồ-tài-liệu-liên-quan)

---

## 1. Tổng quan luồng hoạt động mới của hệ thống

Hãy hình dung hệ thống điểm danh giống một **bác bảo vệ kỹ thuật số** gồm 3 tầng phối hợp với nhau:

```mermaid
flowchart LR
  Cam["Trình duyệt (Camera Web)<br/>Xin challenge RB/BR · Nháy đèn · Chụp mặt"] -->|"Gửi ảnh + chữ ký challenge"| Java["Backend Java 25 (Spring Boot)<br/>Kiểm chữ ký HMAC & khóa nonce (V15)"]
  Java -->|"HTTP multipart /verify-liveness-and-embed"| AI["Dịch vụ Python AI (FastAPI)<br/>1. FaceLandmarker Pool (4 luồng)<br/>2. ONNX PAD (2.7x + 4.0x)<br/>3. Umeyama 5 điểm + FQA<br/>4. ArcFace 512-D (FP32 ONNX)"]
  AI -->|"is_real + vector 512-D + quality"| Java
  Java -->|"Tìm Top-2 bằng HNSW (<=>) trên vector(512)"| PG[("PostgreSQL 17 + pgvector 0.8.7<br/>Flyway V16 HNSW Index")]
  Java -->|"Quy đổi Platt Calibration (% tin cậy thật)"| Cam
```

---

## 2. Giải thích từng chặng nâng cấp (AI-1 → AI-4)

### Chặng AI-1 — Nhìn đúng người (Alignment + FQA + ArcFace 512-D + Platt)

- **Vấn đề cũ:**
  1. Cắt khuôn mặt theo khung chữ nhật thô: sinh viên chỉ cần hơi nghiêng đầu là vector sinh ra bị lệch mạnh.
  2. Không có cổng lọc chất lượng ảnh: ảnh mờ nhòe, tối hoặc mặt quay ngang vẫn bị lưu làm ảnh mẫu trong DB.
  3. Dùng model nhỏ `MobileFaceNet 192-D`: không đủ chi tiết để tách bạch hai người khác nhau (trên ảnh mẫu từng chấm điểm nhầm người lạ lên tới `0.69`).
  4. Giao diện lấy điểm `cosine` thô (ví dụ `0.55`) hiển thị thẳng thành `55%` khiến người dùng hiểu nhầm là khớp yếu.
- **Đã làm gì?**
  1. **Căn chỉnh 5 điểm Umeyama ([ai/alignment.py](../../ai/alignment.py)):** Bắt 5 mốc cố định trên mặt (2 mắt, chóp mũi, 2 khóe miệng) rồi xoay/thu/phóng về đúng khung ảnh thẻ `112×112`.
  2. **Cổng chất lượng FQA ([ai/quality.py](../../ai/quality.py)):** Chặn ngay bằng mã lỗi `422` khi ảnh bị mờ (`FACE_BLURRY`), tối (`FACE_POOR_LIGHTING`), quay quá gắt (`FACE_POSE_EXTREME`) hoặc mặt quá nhỏ (`FACE_TOO_SMALL`).
  3. **Nâng cấp model `ArcFace w600k_mbf` 512 chiều ([ai/pipeline.py](../../ai/pipeline.py)):** Mã hóa khuôn mặt thành vector 512 số thực chuẩn hóa $L_2$ qua ONNX Runtime.
  4. **Hiệu chuẩn xác suất Platt ([ai/calibration.py](../../ai/calibration.py), [BiometricMath.java](../../backend/src/main/java/vn/iriaegis/biometrics/BiometricMath.java), [V14__upgrade_embeddings_to_512d.sql](../../backend/src/main/resources/db/migration/V14__upgrade_embeddings_to_512d.sql)):** Đưa điểm thô qua hàm sigmoid đã khớp dữ liệu để hiển thị `% độ tin cậy` đúng bản chất xác suất.
- **Nâng cấp tốt lên thế nào?**
  - Cùng người nhưng bị che một phần tay vẫn đạt `0.6124` (`97.9%` tin cậy), trong khi người lạ rớt từ mức nhầm lẫn `0.69` xuống **`-0.06` / `-0.11`** (`0.0%`).

---

### Chặng AI-2 — Đo kiểm khoa học thay vì đoán cảm tính

- **Vấn đề cũ:** Trước đây chỉ test thử vài ảnh tự chụp nên không có cơ sở định lượng để chốt ngưỡng khớp (`0.40`), ngưỡng trùng (`0.42`), hay biên độ Kiosk (`0.08`).
- **Đã làm gì?**
  - Xây bộ đánh giá tự động 2 track trong `ai/eval/` ([metrics.py](../../ai/eval/metrics.py), [dataset.py](../../ai/eval/dataset.py), [eval_verification.py](../../ai/eval/eval_verification.py), [eval_identification.py](../../ai/eval/eval_identification.py)), chạy benchmark chuẩn trên **6.000 cặp ảnh quốc tế LFW** và giả lập **tìm kiếm 1:N lớp 500 người**, xuất báo cáo & 5 biểu đồ tại [eval-report.md](eval-report.md).
- **Nâng cấp tốt lên thế nào (số đo thật trên LFW)?**

| Chỉ số đánh giá | Trước (`MobileFaceNet 192-D` thô) | Sau (`Umeyama + ArcFace 512-D + Platt`) | Ý nghĩa thực tế |
|---|---:|---:|---|
| **EER** (tỷ lệ sai cân bằng) ↓ | `19.96%` | **`0.43%`** | Lỗi giảm **~46 lần** |
| **TAR @ FAR = 1e-3** ↑ | `18.09%` | **`99.20%`** | Siết nhận nhầm tối đa 1/1.000 người lạ, vẫn nhận đúng 99,2% sinh viên thật |
| **Rank-1 (Kiosk N=500)** ↑ | `28.8%` | **`99.5%`** | Quét trước camera lớp 500 SV, gần như luôn gọi đúng tên |
| **ECE** (sai lệch % tin cậy) ↓ | `0.1974` | **`0.0060`** | Giao diện báo `95%` thì xác suất đúng ngoài đời gần sát `95%` |

---

### Chặng AI-3 — Chống giả mạo 2 góc nhìn & Vé dùng 1 lần chống Replay

- **Vấn đề cũ:**
  1. Model chống ảnh giả chỉ nhìn sát mặt (`2.7x`) nên khó nhìn thấy viền màn hình điện thoại hay tờ giấy in; lại chạy bằng **PyTorch** khiến Docker image `iriaegis-ai` nặng **`2.57 GB`**.
  2. Trình duyệt trước đây tự chớp đèn Đỏ→Xanh cố định (`RB`) và tự kiểm tra ở frontend. Nếu kẻ gian bắt API (Postman/cURL) rồi gửi lại ảnh cũ (**Replay Attack**) thì backend không phát hiện được.
- **Đã làm gì?**
  1. **Ensemble ONNX 2 tỉ lệ & gỡ bỏ PyTorch ([ai/pad.py](../../ai/pad.py)):** Ghép `MiniFASNetV2 (2.7x)` soi da + `MiniFASNetV1SE (4.0x)` soi khung cảnh quanh mặt. Xuất sang ONNX Runtime (độ lệch tối đa so với PyTorch `<= 4.17e-7`) và xóa sạch PyTorch khỏi image runtime.
  2. **Vé challenge ký HMAC-SHA256 dùng 1 lần ([LivenessChallengeService.java](../../backend/src/main/java/vn/iriaegis/biometrics/LivenessChallengeService.java), [V15__liveness_flash_challenges.sql](../../backend/src/main/resources/db/migration/V15__liveness_flash_challenges.sql)):** Giống mã OTP giao dịch: server phát `challenge_id` + thứ tự ngẫu nhiên `RB` hoặc `BR` ký HMAC-SHA256 (hạn 90 giây). Gửi sai thứ tự trả `422`, sửa chữ ký trả `422`, dùng lại lần 2 bị chặn `409 LIVENESS_CHALLENGE_REPLAYED`. Khi lên production có thể bật `IRIAEGIS_REQUIRE_LIVENESS_CHALLENGE=true` ([application.yml](../../backend/src/main/resources/application.yml)) để từ chối `422 LIVENESS_CHALLENGE_REQUIRED` nếu request thiếu challenge.
- **Nâng cấp tốt lên thế nào & giới hạn còn lại?**
  - **Đã đạt:** Docker image `iriaegis-ai` giảm từ **`2.57 GB → 1.63 GB` (-36.6%)**; thời gian PAD + suy luận cục bộ giảm một nửa (**`32.06 ms → 16.45 ms`**).
  - **Giới hạn thật cần nhớ:**
    1. Challenge hiện xác minh thứ tự flash hiển thị từ browser chứ chưa kiểm tra phản xạ màu trực tiếp trên từng frame video tại server; Safari iPhone cũng không khóa phơi sáng phần cứng 100%.
    2. Chưa có tập mẫu đa người dùng gồm ảnh in (`print`) và quay lại màn hình (`screen_replay`) để chốt bộ chỉ số `APCER/ACER` theo chuẩn ISO/IEC 30107-3.

---

### Chặng AI-4 — Tăng sức chịu tải: `pgvector` HNSW + Object Pool + INT8 Quantization

- **Vấn đề cũ:**
  1. **Tìm 1:N kiểu "kéo hết về Java lặp `for`":** Mỗi lần quét Kiosk hay kiểm tra trùng mặt, Java tải toàn bộ vector trong DB về RAM rồi tính cosine từng dòng ($O(N \cdot d)$). Ở quy mô 100.000 vector, riêng quét tuần tự DB đã mất `270.59 ms`.
  2. **Nghẽn cổ chai đa luồng (`self._landmarker_lock`):** Cả dịch vụ Python AI trước đây chỉ giữ **1** thực thể MediaPipe kèm ổ khóa `threading.Lock()`. Khi 8–16 sinh viên bấm điểm danh cùng lúc, tất cả phải xếp hàng đi qua đúng 1 luồng.
  3. **Chưa biết INT8 Quantization nhanh hơn hay chậm hơn trên CPU thực tế** và `ai/benchmark.py` trước đây đo bằng ảnh nhiễu ngẫu nhiên (`NO_FACE`).
- **Đã làm gì?**
  1. **Index `pgvector 0.8.7-pg17` HNSW ([V16__pgvector_hnsw_index.sql](../../backend/src/main/resources/db/migration/V16__pgvector_hnsw_index.sql), [BiometricVerification.java](../../backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java)):** Lưu thêm cột `embedding_vec vector(512)` và đánh chỉ mục đồ thị **HNSW** (`m=16, ef_construction=64`). Khi tìm kiếm 512-D, Java truyền vector xuống PostgreSQL chạy `ORDER BY embedding_vec <=> cast(:probe AS vector) LIMIT 2` kèm `ef_search = 64` và `hnsw.iterative_scan = relaxed_order`.
  2. **Pool 4 máy MediaPipe ([ai/pipeline.py](../../ai/pipeline.py), `IRIAEGIS_LANDMARKER_POOL_SIZE=4`):** Giống HikariCP cho DB connection — giữ sẵn 4 `FaceLandmarker` trong `queue.Queue`, mỗi request mượn 1 máy để chạy song song thật sự.
  3. **Đo đối chứng INT8 QDQ & tải thật trên 24 ảnh LFW ([quantize_arcface_int8.py](../../ai/scripts/quantize_arcface_int8.py), [benchmark.py](../../ai/benchmark.py), [systems-benchmark.md](systems-benchmark.md)):** Nén tĩnh `w600k_mbf.onnx` bằng 200 ảnh thật, test lại đủ 6.000 cặp LFW và chạy tải đồng thời `1, 4, 8, 16` luồng.
- **Nâng cấp tốt lên thế nào (số đo thật)?**
  - **Tìm kiếm 100.000 vector:** giảm từ **`270.59 ms → 9.82 ms` P50** (**nhanh hơn 27,5×**), P95 `14.66 ms`. Ở lớp học `N = 100`: **`1.25 ms`**, `Recall@10 = 1.000`.
  - **Chịu tải đồng thời (24 ảnh LFW thật qua full pipeline):**
    - `C = 8`: tốc độ tăng **`83.02 → 105.88 RPS` (+27,5%)**, P50 giảm **-27,0%**.
    - `C = 16`: tốc độ tăng **`82.81 → 108.23 RPS` (+30,7%)**, P50 giảm từ **`173.87 → 119.01 ms` (-31,6%)**.
  - **Phát hiện quan trọng từ INT8 Quantization:** Model nhẹ đi **3,87×** (`12.99 → 3.36 MB`) và giữ nguyên độ chính xác (`EER 0.4339% → 0.3672%`), **nhưng chậm hơn 1,59× trên CPU x86 thử nghiệm (`9.47 → 15.09 ms`)** vì mạng `MobileFaceNet` dùng nhiều lớp `DepthwiseConv2D`, chi phí node `QuantizeLinear`/`DequantizeLinear` trên CPU không có tập lệnh VNNI lớn hơn phần tính toán tiết kiệm được. Nhờ đo thật nên mình **giữ FP32 cho server CPU** và cất file INT8 `3.36 MB` cho edge/ARM.

---

## 3. Từ điển Thuật ngữ AI & Systems (Tra cứu nhanh)

### Nhóm A: Nhận diện khuôn mặt (Face Recognition)

| Thuật ngữ | Hiểu nhanh trong 1 câu | Gắn với thực tế Full-Stack / Hệ thống |
|---|---|---|
| **Embedding (`512-D` vector)** | Mảng 512 con số đại diện đặc trưng bất biến của một khuôn mặt. | Giống "dấu vân tay số": hai ảnh khác ánh sáng của cùng 1 người cho 2 vector gần nhau trong không gian 512 chiều. |
| **Cosine Similarity** | Độ đo góc giữa 2 vector, giá trị từ `-1` đến `1`. | `1.0` = giống hệt nhau; ~`0` = hai người khác nhau. Hệ thống chọn ngưỡng khớp `0.40` (512-D). |
| **Umeyama 5-point Alignment** | Phép biến đổi hình học (xoay, tỉ lệ, tịnh tiến) đưa 5 mốc mặt về vị trí chuẩn. | Giống việc xoay thẳng mọi ảnh chụp tự do thành đúng chuẩn "ảnh thẻ `112×112`" trước khi chấm điểm. |
| **FQA (Face Quality Assessment)** | Lớp kiểm duyệt độ nét (Laplacian), ánh sáng, kích thước và góc xoay 3D (`solvePnP`). | Giống bước validate payload đầu API: chặn ảnh rác trước khi làm bẩn database sinh trắc học. |
| **Platt Calibration** | Hàm logistic (`sigmoid`) đổi điểm cosine thô sang xác suất thật `0%–100%`. | Khắc phục việc `cosine = 0.55` bị hiểu nhầm thành "chỉ khớp 55%", giúp UI hiển thị trung thực. |

### Nhóm B: Chỉ số đo độ chính xác sinh trắc học (Biometric Metrics)

| Thuật ngữ | Hiểu nhanh trong 1 câu | Mẹo nhớ & Con số của dự án |
|---|---|---|
| **FAR / TAR** | **FAR**: tỷ lệ nhận nhầm người lạ; **TAR**: tỷ lệ nhận đúng người thật. | Bảo mật càng chặt thì `FAR` càng nhỏ. Với mức nhận nhầm tối đa `FAR = 0.1%` (`1e-3`), hệ thống đạt `TAR = 99.20%`. |
| **EER (Equal Error Rate)** | Điểm ngưỡng mà tỷ lệ nhận nhầm người lạ = tỷ lệ từ chối nhầm người thật. | **Càng thấp càng tốt**. Hệ thống giảm `EER` từ `19.96%` xuống `0.43%`. |
| **ECE (Expected Calibration Error)** | Sai số trung bình giữa `% tự tin` hệ thống báo với `% đúng thật` ngoài đời. | **Càng gần `0` càng chuẩn**. Hệ thống giảm `ECE` từ `0.1974` xuống `0.0060`. |
| **1:1 vs 1:N** | **1:1** = xác minh đúng người đã khai báo; **1:N** = tìm xem mặt này là ai trong danh sách N người. | Điểm danh QR cá nhân là **1:1**; quét Kiosk chung cả lớp là **1:N**. |
| **Rank-1** | Trong tìm kiếm 1:N, tỷ lệ người đứng top 1 giống nhất chính là đúng sinh viên cần tìm. | Hệ thống đạt `99.5%` ở lớp 500 người (bản cũ chỉ `28.8%`). |

### Nhóm C: Chống giả mạo & Bảo mật (PAD & Security)

| Thuật ngữ | Hiểu nhanh trong 1 câu | Mẹo nhớ & Con số của dự án |
|---|---|---|
| **PAD (Presentation Attack Detection)** | Phát hiện kẻ gian dùng ảnh in, điện thoại hoặc video giả làm người thật. | Chia làm **Passive PAD** (AI nhìn 1 ảnh tĩnh: `MiniFASNet` `2.7x + 4.0x`) và **Active Liveness** (chớp mắt, quay đầu, nháy đèn). |
| **APCER / BPCER / ACER** | Chuẩn ISO/IEC 30107-3: tỷ lệ ảnh giả lọt (`APCER`), người thật bị chặn nhầm (`BPCER`), và trung bình (`ACER`). | Hiện đã có sẵn harness `eval_pad.py`, còn chờ bạn thu thêm ảnh giả thực tế để đo 3 số này. |
| **Replay Attack & HMAC Nonce** | Bắt gói tin cũ gửi lại qua API để qua mặt liveness; **Nonce HMAC** là vé dùng 1 lần có chữ ký server. | Giống OTP/CSRF token có TTL 90 giây: sai chữ ký trả `422`, gửi lại lần 2 bị chặn `409`. |

### Nhóm D: Tối ưu hiệu năng & Cơ sở dữ liệu vector (Systems & ML Ops)

| Thuật ngữ | Hiểu nhanh trong 1 câu | Liên hệ với bài toán Backend |
|---|---|---|
| **pgvector & HNSW** | Extension Postgres cho kiểu `vector`; **HNSW** là index đồ thị nhiều lớp để tìm hàng xóm gần nhất trong $O(\log N)$. | B-Tree không tìm theo khoảng cách vector 512 chiều được nên cần HNSW. Giúp 100K vector giảm từ `270.59 ms` xuống `9.82 ms`. |
| **`m`, `ef_construction`, `ef_search`** | 3 tham số HNSW: số cạnh mỗi nút (`m=16`), độ kỹ lúc dựng index (`64`), độ kỹ lúc truy vấn (`32/64/128`). | Tăng `ef_search` tăng độ chính xác (`Recall`) nhưng đổi lại tốn thêm vài mili-giây truy vấn. |
| **Recall@10** | Tỷ lệ trùng giữa Top-10 do HNSW tìm nhanh và Top-10 chuẩn xác khi quét toàn bảng. | Lớp `N = 100` đạt `1.000`. Ở tập tổng hợp `100K` bị nhiễu 512 chiều quá lớn ($\sigma\sqrt{512}=1.81$) nên `Recall@10` đo được là `0.414`. |
| **P50 / P95 / P99 & RPS** | **P50**: trung vị; **P95/P99**: độ trễ ở 5%/1% ca chậm nhất; **RPS**: số request xong trong 1 giây. | Production luôn theo dõi **P95** để đảm bảo giờ cao điểm người dùng chậm nhất vẫn thấy mượt. |
| **Object Pool (`FaceLandmarker` Pool)** | Giữ sẵn N bộ xử lý (`4`) trong hàng đợi an toàn luồng thay vì dùng 1 lock chung. | Giống hệt **HikariCP Connection Pool** ở Spring Boot: 16 request tới không phải chờ nối đuôi nhau qua 1 nút cổ chai. |
| **INT8 Static Quantization (QDQ)** | Nén trọng số AI từ số thực 32-bit xuống số nguyên 8-bit dựa trên dải min/max đo bằng ảnh thật. | Giảm size file **3,87×** (`12.99 → 3.36 MB`), nhưng CPU x86 không VNNI tốn phí QDQ nên chậm hơn FP32 (`9.47 → 15.09 ms`). |

---

## 4. Hỏi – Đáp nhanh khi bảo vệ đồ án / phỏng vấn

1. **Tại sao không dùng luôn file INT8 nhẹ 3,36 MB cho server Docker?**
   Vì benchmark thực tế chứng minh INT8 QDQ giảm `EER` rất tốt (`0.4339% → 0.3672%`) nhưng **tăng độ trễ P50 trên CPU server từ `9.47 ms → 15.09 ms`** do `MobileFaceNet` nhiều lớp `DepthwiseConv2D` gặp chi phí ép kiểu QDQ khi CPU không bật tăng tốc VNNI. Giữ **FP32** cho server là quyết định dựa trên số đo thật.
2. **Tại sao cần `Umeyama Alignment` nếu chỉ detect khuôn mặt bằng bounding box là được rồi?**
   Model ArcFace được huấn luyện trên ảnh đã cố định vị trí mắt–mũi–miệng trong khung `112×112`. Chỉ cần đầu nghiêng 15° hoặc lệch khung, pixel rơi sai vị trí khiến vector cosine tụt rất mạnh — chính là nguyên nhân khiến bản baseline cũ đạt `EER = 19.96%` (và giảm xuống `0.83%` ngay khi thêm căn chỉnh trên chính model 192-D cũ).
3. **Tại sao `pgvector` cần thêm `hnsw.iterative_scan = relaxed_order` trong Java?**
   Vì truy vấn Kiosk 1:N có lọc `WHERE e.subject_id = :subject`. Nếu HNSW chỉ duyệt đúng `ef_search = 64` nút gần nhất trong toàn trường rồi mới lọc môn học, lớp ít người có thể bị trả thiếu dòng. `iterative_scan` (có từ `pgvector 0.8`) tự động đi tiếp trên đồ thị cho đến khi gom đủ ứng viên trong môn đó.
4. **Tại sao trong báo cáo 100.000 vector lại ghi `Recall@10 = 0.414` chứ không phải `0.99`?**
   Vì script tổng hợp cộng nhiễu chuẩn $\sigma = 0.08$ cho từng chiều trong 512 chiều: độ dài vector nhiễu kỳ vọng là $0.08\sqrt{512} \approx 1.81$, lớn hơn độ dài vector gốc (`1.0`), làm dữ liệu mất tính phân cụm (curse of dimensionality). Ở quy mô lớp học thực (`N = 100`), HNSW đạt `Recall@10 = 1.000`, còn điểm ăn tiền ở 100K là chứng minh **độ trễ không phình tuyến tính (`270.59 ms → 9.82 ms`)** và chạy gọn dưới `1 GiB` RAM.
5. **Điểm yếu lớn nhất còn lại của hệ thống sinh trắc hiện nay là gì?**
   Hai điểm thẳng thắn nhất: (1) chưa thu thập dữ liệu đa người dùng ngoài thực tế gồm ảnh in/màn hình để đo `APCER/ACER` cho PAD, và (2) ở production cần bật `IRIAEGIS_REQUIRE_LIVENESS_CHALLENGE=true` để ép mọi request đều phải qua vé nonce từ server.

---

## 5. Bản đồ tài liệu liên quan

| Cần đọc về... | Mở file |
|---|---|
| Kiến thức CS/AI nền tảng học sâu hơn | [ai-cs-study-guide.md](ai-cs-study-guide.md) |
| Kế hoạch 4 chặng & dòng tóm tắt ghi vào CV | [ai-engineering.md](ai-engineering.md) |
| Báo cáo đo độ chính xác 6.000 cặp LFW & Platt | [eval-report.md](eval-report.md) |
| Báo cáo hiệu năng `pgvector`, Pool & INT8 | [systems-benchmark.md](systems-benchmark.md) |
| Trạng thái bàn giao & lệnh kiểm thử toàn hệ thống | [handoff.md](handoff.md) |
