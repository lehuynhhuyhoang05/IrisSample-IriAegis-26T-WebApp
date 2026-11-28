# Sổ tay Kiến thức AI Engineer & Computer Science — Dự án IriAegis

Tài liệu này tổng hợp nền tảng lý thuyết **AI / Computer Vision / Biometrics** và **Computer Science / ML Systems** gắn trực tiếp với mã nguồn IriAegis, phục vụ cho việc **tự học chuyên sâu**, **viết CV** và **trả lời phỏng vấn kỹ thuật**.

---

## 1. Face Alignment & Hình học Thị giác máy tính (Computer Vision)

### Vấn đề thực tế trong IriAegis
Ở phiên bản baseline (`ai/pipeline.py`), `MediaPipe FaceLandmarker` trích xuất được **478 mốc khuôn mặt**, nhưng code chỉ lấy hình chữ nhật bao ngoài `(min_x, max_x, min_y, max_y)` rồi `cv2.resize` về `112×112`. Cách cắt thô này làm:
- Khuôn mặt bị méo tỷ lệ (aspect ratio distortion) nếu bounding box không vuông.
- Khuôn mặt nghiêng đầu (in-plane roll) không được xoay thẳng → vị trí mắt/mũi/miệng bị lệch khỏi lưới feature map mà mạng CNN/MobileFaceNet đã học.

### Giải pháp chuẩn: 5-Point Similarity Transform (Thuật toán Umeyama)
Các mô hình nhận diện hiện đại (ArcFace / InsightFace) yêu cầu đầu vào `112×112` đã căn chỉnh sao cho **5 điểm mốc chuẩn** (tâm mắt trái, tâm mắt phải, chóp mũi, khóe miệng trái, khóe miệng phải) khớp về tọa độ chuẩn:
- Mắt trái: `(38.29, 51.70)` · Mắt phải: `(73.53, 51.50)` · Mũi: `(56.03, 71.74)`
- Miệng trái: `(41.55, 92.37)` · Miệng phải: `(70.73, 92.20)`

**Kiến thức toán cần nhớ:**
- **Similarity Transform** (4 bậc tự do: tịnh tiến $t_x, t_y$, xoay $\theta$, phóng đại đều $s$) bảo toàn góc và tỷ lệ khuôn mặt, ma trận biến đổi có dạng:
  $$M = \begin{bmatrix} s\cos\theta & -s\sin\theta & t_x \\ s\sin\theta & s\cos\theta & t_y \end{bmatrix}$$
- Không dùng **Full Affine (6 DOF)** hay **Homography (8 DOF)** cho 5 điểm mặt vì chúng gây kéo nghiêng (shear) làm biến dạng hình học khuôn mặt thật.
- Trong OpenCV: dùng `cv2.estimateAffinePartial2D(src_5pts, dst_5pts, method=cv2.LMEDS)` rồi `cv2.warpAffine(..., (112, 112))`.

### Face Quality Assessment (FQA — Cổng lọc chất lượng ảnh)
Trước khi đăng ký mẫu (enrollment) hoặc xác minh, cần lọc ảnh kém chất lượng bằng 3 chỉ số nhanh (< 3 ms CPU):
1. **Độ nét (Blur):** `cv2.Laplacian(gray, cv2.CV_64F).var()`. Ảnh mờ có phương sai đạo hàm bậc hai thấp (ngưỡng thực nghiệm thường ~40–80 tùy camera).
2. **Góc đầu 3D (Head Pose — Yaw / Pitch / Roll):** Giải bài toán **PnP (`cv2.solvePnP`)** từ 6 điểm 2D MediaPipe ánh xạ sang mô hình đầu 3D chuẩn → lọc ảnh quay ngang quá `±25°` hoặc cúi/ngẩng quá `±20°`.
3. **Chiếu sáng & kích thước mặt:** Kiểm tra độ sáng trung bình vùng mặt (tránh ngược sáng quá tối hoặc cháy sáng) và khoảng cách 2 đồng tử (inter-ocular distance $\ge 40\text{ px}$).

---

## 2. Deep Metric Learning & Vì sao Mặt bạn vs Donald Trump lại ra "69%"?

### Bản chất toán học của Face Embedding
Mạng nhận diện khuôn mặt ánh xạ ảnh khuôn mặt $x \in \mathbb{R}^{112 \times 112 \times 3}$ sang vector đơn vị trên siêu cầu $S^{d-1}$:
$$e = \frac{f_\theta(x)}{\|f_\theta(x)\|_2} \in \mathbb{R}^d, \quad \|e\|_2 = 1$$
Độ tương đồng cosine giữa hai vector đơn vị chính là tích vô hướng:
$$\cos(\theta) = \langle e_1, e_2 \rangle \in [-1, 1]$$

### Tại sao `mobile_face_net.tflite` (192-D) cho ra `0.69` giữa 2 người hoàn toàn khác nhau?
1. **Thiếu 5-point Alignment:** Khi mắt/mũi/miệng bị méo lệch, mạng chỉ bám vào đặc trưng tần số thấp chung của "khuôn mặt người" thay vì đặc trưng danh tính.
2. **Representation Anisotropy (Co cụm hình nón):** Các mô hình nhẹ đời cũ (MobileFaceNet 192-D) không ép phân bố đều trên toàn mặt cầu $S^{d-1}$ → mọi khuôn mặt người nằm gọn trong một nón hẹp → hai người bất kỳ vẫn có raw cosine `0.45 – 0.70`.
3. **Ngộ nhận toán học khi in `cosine * 100%`:** $\cos(\theta) = 0.69$ **không phải xác suất giống nhau 69%**. Đó chỉ là góc $\theta \approx 46^\circ$ trong một không gian có tâm lệch.

### ArcFace — Additive Angular Margin Loss
Các model hiện đại như InsightFace **ArcFace (`w600k_mbf` / `w600k_r50`, 512-D)** cộng thêm một biên góc $m$ (thường $m = 0.5\text{ rad}$) trực tiếp vào góc $\theta_{y_i}$ của lớp đúng trong lúc huấn luyện:
$$L = -\frac{1}{N} \sum_{i=1}^{N} \log \frac{e^{s \cos(\theta_{y_i} + m)}}{e^{s \cos(\theta_{y_i} + m)} + \sum_{j \neq y_i} e^{s \cos \theta_j}}$$
**Tác dụng:** Ép vector cùng 1 người co chặt vào tâm lớp và đẩy người khác nhau ra xa gần trực giao ($\cos \approx 0.00 - 0.15$). Nhờ đó khoảng cách tách biệt giữa Genuine và Impostor rộng gấp nhiều lần.

### Score Calibration (Hiệu chỉnh điểm sang xác suất thật)
Thay vì hiển thị raw `cosine * 100`, kỹ sư AI huấn luyện một hàm **Platt Scaling / Logistic Calibration** trên tập validation (tách biệt theo người):
$$P(\text{same} \mid s) = \sigma(a \cdot s + b) = \frac{1}{1 + e^{-(as + b)}}$$
Khi đó điểm hiển thị ra UI có ý nghĩa xác suất thống kê thật (ví dụ Impostor `0.12` → `~1%`, Genuine `0.68` → `~99%`).

---

## 3. Đánh giá Hệ thống Sinh trắc học chuẩn Quốc tế (NIST FRTE & ISO/IEC 30107-3)

Đây là phần **nhà tuyển dụng AI Engineer hỏi nhiều nhất** khi thấy dự án Face Recognition trong CV.

### 3.1. Xác minh 1:1 (Verification — `POST /attendance/verify`)
- **Genuine pair:** 2 ảnh của **cùng 1 người** (chụp ở 2 phiên/điều kiện ánh sáng khác nhau).
- **Impostor pair:** 2 ảnh của **2 người khác nhau**.
- **FMR (False Match Rate / FAR):** Tỷ lệ cặp *khác người* bị chấp nhận nhầm (rủi ro **an ninh / điểm danh hộ**).
- **FNMR (False Non-Match Rate / FRR):** Tỷ lệ cặp *cùng người* bị từ chối nhầm (rủi ro **trải nghiệm người dùng**). $\text{TAR} = 1 - \text{FNMR}$.
- **EER (Equal Error Rate):** Điểm trên đường cong ROC/DET nơi $\text{FMR} = \text{FNMR}$. EER càng thấp, model càng tốt.
- **Chuẩn báo cáo CV:** Không bao giờ chỉ báo "Accuracy 99%". Phải báo **`TAR @ FAR = 1e-3`** (hoặc `1e-4`) và **`EER`** kèm kích thước tập test (bao nhiêu người, bao nhiêu cặp).

### 3.2. Nhận diện 1:N (Identification — Kiosk `POST /attendance/identify`)
- Khi lớp có $N$ sinh viên đăng ký, xác suất để 1 người lạ bị nhận nhầm thành *ít nhất một* sinh viên trong lớp là:
  $$\text{FPIR}(N) = 1 - (1 - \text{FMR})^N \approx N \cdot \text{FMR}$$
- **Hệ quả kỹ thuật:** Nếu ngưỡng 1:1 có $\text{FMR} = 10^{-3}$ (0.1%), thì với lớp $N = 100$ sinh viên, $\text{FPIR} \approx 9.5\%$ (cứ 10 người lạ thì gần 1 người lọt qua!). Vì vậy bài toán 1:N **bắt buộc** dùng ngưỡng cao hơn 1:1 VÀ kiểm tra **margin `top1 - top2`** (`MIN_IDENTIFY_MARGIN` trong `BiometricVerification.java`).
- **Chỉ số đo 1:N:** **Rank-1 Accuracy**, **FNIR @ FPIR = $10^{-2}$**.

### 3.3. Chống giả mạo — PAD (Chuẩn ISO/IEC 30107-3)
- **APCER (Attack Presentation Classification Error Rate):** Tỷ lệ mẫu tấn công (ảnh in, màn hình điện thoại, video phát lại) bị phân loại nhầm là người thật. Phải báo riêng theo từng loại tấn công (print / replay / mask) và lấy `max`.
- **BPCER (Bona Fide Presentation Classification Error Rate):** Tỷ lệ người thật bị từ chối nhầm là giả.
- **ACER (Average Classification Error Rate):** $\text{ACER} = \frac{\text{APCER} + \text{BPCER}}{2}$.
- **Kiến trúc PAD vững chắc:** Kết hợp **Multi-scale Passive PAD** (`MiniFASNetV2 2.7` + `MiniFASNetV1SE 4.0` — nhìn cả texture da mặt lẫn viền màn hình xung quanh) + **Active Liveness** (chớp mắt EAR + challenge ngẫu nhiên do server phát nonce).

---

## 4. Cấu trúc dữ liệu & Tìm kiếm Vector (Computer Science — Algorithms)

### Nút cổ chai hiện tại
Trong `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`, truy vấn Kiosk 1:N đang đọc toàn bộ `student_face_embedding` dạng `real[]` về Java rồi tính cosine lần lượt từng sinh viên:
- Độ phức tạp thời gian: $O(N \cdot d)$ mỗi truy vấn (với $N$ sinh viên, $d = 512$ chiều).
- Phù hợp cho 1 lớp 50–200 sinh viên, nhưng nếu mở rộng toàn trường ($N = 50.000$ sinh viên) thì linear scan + kéo mạng toàn bộ vector sẽ chậm và tốn RAM.

### Giải pháp chuẩn CS: `pgvector` + HNSW (Hierarchical Navigable Small World)
- **HNSW** là cấu trúc đồ thị nhiều tầng lấy cảm hứng từ **Skip List** kết hợp **Small-World Graph**: tầng trên thưa để nhảy bước dài, tầng dưới dày để dò chính xác vùng lân cận.
- Độ phức tạp truy vấn trung bình: **$O(\log N)$** với độ chính xác recall > 99%.
- **3 siêu tham số cần nắm khi phỏng vấn:**
  - `m`: số cạnh tối đa mỗi node (mặc định 16; tăng `m` tăng recall nhưng tốn RAM & build chậm hơn).
  - `ef_construction`: độ rộng danh sách ứng viên khi xây index (mặc định 64).
  - `ef_search`: độ rộng khi truy vấn (tinh chỉnh trade-off latency ↔ recall lúc chạy).
- **Đẳng thức hình học trên siêu cầu đơn vị:** Khi mọi embedding đã chuẩn hóa $L_2$ ($\|a\|_2 = \|b\|_2 = 1$):
  $$\|a - b\|_2^2 = \|a\|_2^2 + \|b\|_2^2 - 2\langle a, b\rangle = 2 - 2\cos(a, b)$$
  Do đó tìm kiếm Nearest Neighbor theo **L2 distance**, **Inner Product (`<#>`)** và **Cosine Distance (`<=>`)** cho ra **cùng thứ tự xếp hạng**.

---

## 5. Tối ưu Suy luận & Hệ thống ML (ML Systems / OS / Concurrency)

### Nút cổ chai hiện tại trong `ai/pipeline.py`
- `self._tflite_lock = threading.Lock()` và `self._landmarker_lock = threading.Lock()` đang **khóa toàn cục** → khi 20 sinh viên quét QR cùng lúc trong 20 giây, mọi request bị xếp hàng tuần tự (concurrency = 1).
- Chạy kết hợp PyTorch (`MiniFASNetV2`) + LiteRT/TFLite (`MobileFaceNet`) + MediaPipe trong cùng 1 process → tốn RAM tải cả 2 runtime nặng (`torch` + `ai_edge_litert`).

### Hướng tối ưu chuẩn AI Systems Engineer
1. **Thống nhất Runtime sang ONNX Runtime (ORT):** Chuyển cả `MiniFASNetV2 (.pth)` và `ArcFace` về `.onnx` → bỏ hẳn dependency PyTorch nặng (~800 MB RAM/image) khỏi container production, rút gọn Docker image và tận dụng tối ưu đồ thị (Conv+BN fusion, AVX2/AVX-512/VNNI).
2. **Quantization (INT8 / FP16):**
   - **Dynamic INT8 Quantization:** Lượng tử hóa trọng số sang `int8` lúc tĩnh, kích hoạt lúc chạy.
   - **Static INT8 Quantization:** Dùng tập calibration (~200–500 ảnh mặt) để đo dải phân phối activation → nhanh hơn 1.5–3× trên CPU, giảm 4× dung lượng model; luôn phải kiểm chứng độ lệch EER/TAR trước và sau lượng tử hóa.
3. **Concurrency & Profiling:**
   - Dùng `onnxruntime.InferenceSession` (thread-safe cho nhiều `run()` đồng thời) + cấu hình `intra_op_num_threads` / `inter_op_num_threads` hợp lý với số core CPU.
   - Đo phân vị độ trễ **P50 / P95 / P99** và **throughput (RPS)** ở concurrency 1 / 4 / 8 / 16 thay vì chỉ đo trung bình (`mean` dễ che giấu tail latency).

---

## 6. Bảo mật Sinh trắc học & Tính nhất quán Hệ thống (CS Security & Distributed Systems)

1. **Chống Replay Attack bằng Server-Issued Challenge Nonce:**
   - Hiện tại liveness chủ động chạy trên trình duyệt, nhưng kẻ tấn công có thể giả mạo API hoặc gửi lại ảnh chụp cũ.
   - Chuẩn bảo mật: Server cấp `challenge_id` + chuỗi hành động ngẫu nhiên (ví dụ: `"BLINK"` hoặc `"TURN_LEFT"`, TTL 30 giây, dùng 1 lần) gắn với `verify_session`; backend xác minh bằng chứng khớp đúng challenge chưa hết hạn.
2. **Concurrency Control (đã triển khai trong IriAegis):**
   - Dùng PostgreSQL transaction-scoped advisory lock (`pg_advisory_xact_lock`) trong `BiometricVerification.java` để chặn race condition khi 2 request đăng ký cùng một khuôn mặt cho 2 tài khoản sinh viên song song.
3. **Quyền riêng tư mẫu sinh trắc học (Biometric Template Protection):**
   - Không lưu ảnh gốc công khai; mã hóa embedding lúc nghỉ (**Encryption at Rest**); tìm hiểu thêm **Cancelable Biometrics** (biến đổi không đảo ngược có tham số khóa để có thể thu hồi và cấp lại template nếu bị lộ).

---

## 7. Bộ câu hỏi phỏng vấn mẫu để bạn tự ôn

1. *Tại sao cùng một khuôn mặt chụp nghiêng $20^\circ$ lại giảm cosine mạnh nếu không có Face Alignment?*
2. *Giải thích sự khác nhau giữa Softmax Loss và ArcFace Loss về mặt hình học trên siêu cầu đơn vị.*
3. *Nếu hệ thống 1:1 của bạn có `FAR = 0.1%`, chuyện gì xảy ra khi đem nguyên ngưỡng đó sang Kiosk 1:N cho lớp 100 sinh viên?*
4. *Vì sao không nên hiển thị `cosine * 100%` ra màn hình cho người dùng cuối? Bạn hiệu chỉnh điểm thế nào?*
5. *Phân biệt `APCER`, `BPCER`, `ACER` theo chuẩn ISO/IEC 30107-3. Tại sao phải tách theo từng loại attack?*
6. *HNSW hoạt động thế nào và tại sao nó nhanh hơn linear scan? Trade-off của `M`, `ef_construction`, `ef_search` là gì?*
7. *Khi lượng tử hóa model Face Recognition xuống INT8, bạn cần đo kiểm gì để chắc chắn không làm hỏng bảo mật?*
