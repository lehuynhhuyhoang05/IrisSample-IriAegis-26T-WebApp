# Giáo trình Chuyên sâu AI Engineer & Computer Science cho Full-Stack Developer — Dự án IriAegis

> **Đối tượng:** Lập trình viên có nền tảng **Full-Stack (React / Java Spring Boot / SQL / Docker)** muốn hiểu **đến tận gốc bản chất toán học, thuật toán, hệ thống** của bài toán Nhận diện khuôn mặt & Chống giả mạo (Biometric AI), đủ năng lực triển khai, giải thích trade-off và trả lời phỏng vấn ở vị trí **AI Engineer / Applied ML / Backend-CS**.

---

## Chương 0. Bản đồ tư duy: Ánh xạ từ Full-Stack sang AI & CS

Nếu bạn đã quen làm Web/Backend, hầu hết khái niệm trong Biometric AI đều có khái niệm tương đương rất gần với những gì bạn đã làm hàng ngày:

| Khái niệm trong AI / Biometrics | Tương đương gần nhất trong Full-Stack / CS | Bản chất cốt lõi cần nắm |
|---|---|---|
| **Face Embedding** (vector 512-D) | **Semantic Hash** (nhưng *bảo toàn khoảng cách*) | Khác với SHA-256 (đổi 1 bit là ra hash hoàn toàn khác), embedding ép 2 ảnh *cùng 1 người* ra 2 vector **gần nhau**, còn *khác người* ra 2 vector **xa nhau**. |
| **5-Point Face Alignment (Umeyama)** | **CSS `transform: matrix(...)`** chuẩn hóa layout | Xoay, tịnh tiến và phóng to/thu nhỏ ảnh mặt để 2 mắt, mũi, 2 khóe miệng luôn nằm đúng tọa độ pixel chuẩn trước khi đưa vào mạng neural. |
| **Cosine Similarity** | **Đo góc giữa 2 mũi tên** | Không phải phần trăm giống nhau! Là $\cos(\theta)$ của góc giữa 2 vector đơn vị trong không gian 512 chiều. |
| **Score Calibration (Platt Scaling)** | **Ánh xạ điểm thô → xác suất thật** | Giống chuẩn hóa raw score của Elasticsearch sang độ tin cậy $[0, 100\%]$ dựa trên dữ liệu kiểm chứng thực tế. |
| **FAR / FRR / EER / ROC** | **False Positive / False Negative** của hệ thống cảnh báo | Đánh đổi giữa **bảo mật** (chặn điểm danh hộ — giảm FAR) và **trải nghiệm** (không bắt sinh viên quét lại nhiều lần — giảm FRR). |
| **HNSW (`pgvector`)** | **Skip List + B-Tree nhiều tầng** cho vector | Tìm $k$ vector gần nhất trong $O(\log N)$ thay vì `SELECT *` rồi vòng `for` $O(N \cdot d)$ trong Java. |
| **ONNX Runtime Session Pool** | **HikariCP / Tomcat Thread Pool** | Quản lý thực thi song song trên CPU/GPU mà không cần `synchronized` / `threading.Lock()` toàn cục. |
| **INT8 Quantization** | **Nén kiểu dữ liệu `float32` → `int8`** + SIMD | Giảm 4× dung lượng RAM/băng thông, tăng tốc 2–3× nhờ tập lệnh vector CPU (AVX2 / AVX-512 VNNI) với sai số accuracy có kiểm soát. |

---

## Chương 1. Computer Vision Geometry — Face Alignment & Face Quality Assessment

### 1.1. Tại sao cắt bounding box (`ai/pipeline.py` hiện tại) phá hỏng độ chính xác?

Mở [ai/pipeline.py](file:///d:/Study/Project_HKDN/iris-aegis-web/ai/pipeline.py#L150-L190), pipeline hiện tại chạy `MediaPipe FaceLandmarker` ra **478 mốc khuôn mặt**, sau đó làm:
```python
raw_x0, raw_x1 = min(xs), max(xs)
raw_y0, raw_y1 = min(ys), max(ys)
face_crop = image_bgr[y0:y1, x0:x1]
resized = cv2.resize(face_rgb, (112, 112))
```
Vấn đề hình học xảy ra ở đây:
1. **Méo tỷ lệ (Aspect Ratio Distortion):** Nếu người dùng hơi ngẩng mặt hoặc khung bounding box rộng $180\text{px} \times$ cao $240\text{px}$, `cv2.resize(..., (112, 112))` ép lùn khuôn mặt theo trục dọc.
2. **Không khử góc nghiêng đầu (In-plane Roll):** Nếu sinh viên nghiêng đầu $15^\circ$ khi chụp webcam, mắt trái cao hơn mắt phải. Mạng CNN (Convolution) có tính **bất biến tịnh tiến (translation equivariant)** nhưng **KHÔNG bất biến xoay (rotation invariant)** ở mức độ tinh vi của nhận diện danh tính.
3. **Lệch phân bố đầu vào (Train–Test Mismatch):** Mọi model ArcFace / MobileFaceNet tiêu chuẩn đều được huấn luyện trên tập MS1MV3 / WebFace600K đã căn chỉnh chặt theo **5 điểm chuẩn ArcFace** trên lưới `112×112`. Đưa ảnh chưa căn chỉnh vào giống như gửi JSON sai schema vào một API — model vẫn chạy không báo lỗi, nhưng chất lượng suy giảm nghiêm trọng.

### 1.2. Toán học của 5-Point Similarity Transform (Thuật toán Umeyama 1991)

Từ 478 landmarks của MediaPipe FaceLandmarker (`refine_landmarks` bật sẵn trong `face_landmarker.task`), ta trích đúng **5 điểm nguồn** $P = \{p_1, \dots, p_5\} \subset \mathbb{R}^2$:
- **Mắt trái** $p_1$: tâm đồng tử trái (`landmark[468]`) — fallback trung điểm khóe mắt `(landmark[33] + landmark[133]) / 2`.
- **Mắt phải** $p_2$: tâm đồng tử phải (`landmark[473]`) — fallback `(landmark[362] + landmark[263]) / 2`.
- **Chóp mũi** $p_3$: `landmark[1]`.
- **Khóe miệng trái** $p_4$: `landmark[61]`.
- **Khóe miệng phải** $p_5$: `landmark[291]`.

Ta ánh xạ $P$ sang **5 điểm đích chuẩn ArcFace `112×112`** $Q = \{q_1, \dots, q_5\}$:
$$Q = \begin{bmatrix} 38.2946 & 51.6963 \\ 73.5318 & 51.5014 \\ 56.0252 & 71.7366 \\ 41.5493 & 92.3655 \\ 70.7299 & 92.2041 \end{bmatrix}$$

**Bài toán tối ưu:** Tìm phép biến đổi **Similarity Transform** (chỉ cho phép **xoay $\theta$**, **co giãn đều $s > 0$**, và **tịnh tiến $t \in \mathbb{R}^2$** — tổng cộng **4 bậc tự do**) sao cho tổng bình phương khoảng cách sai lệch nhỏ nhất:
$$\min_{s, R, t} \sum_{i=1}^{5} \left\| s R p_i + t - q_i \right\|_2^2, \quad R = \begin{bmatrix} \cos\theta & -\sin\theta \\ \sin\theta & \cos\theta \end{bmatrix}$$

**Tại sao dùng Similarity Transform (4 DOF) mà KHÔNG dùng Full Affine (6 DOF) hay Homography (8 DOF)?**
- **Full Affine** cho phép **kéo trượt (shear)** và co giãn khác nhau giữa trục $X$ và trục $Y$ → làm thay đổi hình dạng xương hàm, độ rộng mặt (vốn là đặc trưng nhận diện người này với người khác!).
- **Homography** gây méo phối cảnh mạnh khi 5 điểm chỉ hơi nhiễu vài pixel.
- **Umeyama / `cv2.estimateAffinePartial2D`** tìm nghiệm đóng (closed-form via SVD) cho ma trận $2 \times 3$:
  $$M = \begin{bmatrix} a & -b & t_x \\ b & a & t_y \end{bmatrix} \quad (\text{với } a = s\cos\theta,\; b = s\sin\theta)$$
  Sau đó chỉ 1 dòng `aligned = cv2.warpAffine(image_bgr, M, (112, 112), flags=cv2.INTER_LINEAR, borderValue=0)` tốn **< 0.5 ms CPU**.

**Ví dụ số minh họa:**
Giả sử trên ảnh webcam `640×480`, khoảng cách 2 mắt đo được là $106\text{ px}$ và đầu hơi nghiêng $\theta = 10^\circ$. Trên khung chuẩn ArcFace `112×112`, khoảng cách 2 mắt là $73.53 - 38.29 = 35.24\text{ px}$.
- Hệ số co giãn đều: $s \approx 35.24 / 106 = 0.332$.
- Ma trận $M$ sẽ vừa xoay ngược $-10^\circ$, vừa thu nhỏ đều đúng $0.332\times$, vừa dịch tâm mặt vào đúng giữa `112×112` mà **giữ nguyên 100% tỷ lệ khuôn mặt tự nhiên**.

### 1.3. Face Quality Assessment (FQA) — Cổng lọc đầu vào trước khi chạy AI

Nguyên tắc vàng của ML Production: **Garbage In, Garbage Out**. Một ảnh đăng ký bị mờ, tối om hoặc quay ngang $40^\circ$ sẽ tạo ra một vector "rác" làm giảm độ chính xác suốt cả học kỳ. Ta kiểm tra 4 tiêu chí rẻ (< 3 ms):

1. **Độ nét — Variance of Laplacian:**
   Tích chập ảnh xám vùng mặt (resize chuẩn về `112×112` để ngưỡng không phụ thuộc độ phân giải camera!) với bộ lọc đạo hàm bậc hai rời rạc:
   $$K_{\text{Lap}} = \begin{bmatrix} 0 & 1 & 0 \\ 1 & -4 & 1 \\ 0 & 1 & 0 \end{bmatrix}$$
   Ảnh sắc nét có nhiều cạnh biên (lông mày, mi mắt, viền môi) → đạo hàm bậc hai biến thiên mạnh → $\text{Var}(I * K_{\text{Lap}})$ cao (thường $> 80$). Ảnh rung tay / out-of-focus có cạnh mờ → phương sai tụt xuống $< 35$.
2. **Góc đầu 3D (Head Pose: Yaw / Pitch / Roll) bằng `cv2.solvePnP`:**
   - Mô hình camera lỗ kim (Pinhole Camera Model) chiếu 1 điểm 3D $(X, Y, Z)$ trên đầu chuẩn xuống ảnh 2D $(u, v)$:
     $$s \begin{bmatrix} u \\ v \\ 1 \end{bmatrix} = K \begin{bmatrix} R & t \end{bmatrix} \begin{bmatrix} X \\ Y \\ Z \\ 1 \end{bmatrix}, \quad K = \begin{bmatrix} f & 0 & W/2 \\ 0 & f & H/2 \\ 0 & 0 & 1 \end{bmatrix}$$
   - Biết 6 điểm 2D từ MediaPipe (chóp mũi `1`, cằm `152`, đuôi mắt trái `33`, đuôi mắt phải `263`, khóe miệng trái `61`, khóe miệng phải `291`) và tọa độ 3D chuẩn tương ứng, `cv2.solvePnP` giải ra vector xoay `rvec` → `cv2.Rodrigues` → phân rã góc Euler `(pitch, yaw, roll)`.
   - Ngưỡng thực tế: **Enrollment** yêu cầu chặt (`|yaw| ≤ 20°`, `|pitch| ≤ 15°`, `|roll| ≤ 20°`); **Verify/Kiosk** nới nhẹ hơn một chút (`|yaw| ≤ 30°`, `|pitch| ≤ 22°`).
3. **Độ sáng & độ tương phản (Luminance):**
   Chuyển vùng mặt sang không gian `YCrCb`, đo trung bình kênh sáng $Y \in [0, 255]$. Nếu $\bar{Y} < 45$ (quá tối / ngược sáng) hoặc $\bar{Y} > 225$ (cháy sáng mất chi tiết da) → yêu cầu điều chỉnh ánh sáng.
4. **Khoảng cách đồng tử (Inter-Ocular Distance — IOD):**
   $\text{IOD} = \|p_{\text{left\_eye}} - p_{\text{right\_eye}}\|_2$. Nếu $\text{IOD} < 36\text{ px}$ (đứng quá xa camera) → quá ít pixel cho vùng mắt/mũi để trích đặc trưng tin cậy.

---

## Chương 2. Deep Metric Learning — Giải mã triệt để con số "69% giống Donald Trump"

### 2.1. Từ Classification truyền thống đến Open-Set Metric Learning

Trong bài toán phân loại ảnh thông thường (chó / mèo — **Closed-Set**), tập nhãn cố định ở lớp cuối `Softmax`. Nhưng trong điểm danh IriAegis (**Open-Set**):
- Hôm nay có thêm 50 sinh viên mới chưa từng có mặt lúc huấn luyện model!
- Bạn không thể train lại mạng neural mỗi khi thêm 1 sinh viên.
- Thay vào đó, ta bỏ lớp phân loại cuối, lấy lớp **Embedding Layer** đầu ra (vector $e \in \mathbb{R}^d$, chuẩn hóa $L_2$ sao cho $\|e\|_2 = 1$), rồi so sánh hai khuôn mặt bằng khoảng cách hình học trên **siêu cầu đơn vị $S^{d-1}$**.

### 2.2. ArcFace Loss (Deng et al., CVPR 2019) hoạt động như thế nào?

Với Softmax chuẩn, xác suất lớp đúng $y_i$ là:
$$P_{y_i} = \frac{e^{W_{y_i}^T x_i + b_{y_i}}}{\sum_{j=1}^{C} e^{W_j^T x_i + b_j}}$$
Bỏ bias $b_j = 0$, chuẩn hóa $\|W_j\|_2 = 1$ và $\|x_i\|_2 = 1$ rồi nhân hệ số bán kính siêu cầu $s$ (thường $s = 64$), tích vô hướng trở thành $W_j^T x_i = \cos(\theta_j)$.

**Đột phá của ArcFace (Additive Angular Margin Loss):** Cộng thêm một góc phạt $m$ (thường $m = 0.5\text{ rad} \approx 28.6^\circ$) trực tiếp vào góc $\theta_{y_i}$ của lớp đúng:
$$L_{\text{ArcFace}} = -\frac{1}{N} \sum_{i=1}^{N} \log \frac{e^{s \cos(\theta_{y_i} + m)}}{e^{s \cos(\theta_{y_i} + m)} + \sum_{j \neq y_i} e^{s \cos \theta_j}}$$

**Trực giác hình học (rất dễ nhớ khi phỏng vấn):**
- Để loss nhỏ dù bị cộng phạt thêm $28.6^\circ$, mạng **buộc phải kéo mọi ảnh của cùng một người co sát lại gần tâm lớp** (góc nội lớp nhỏ) và **đẩy tâm của các người khác nhau dạt xa nhau gần vuông góc** ($\theta \approx 80^\circ - 95^\circ \Rightarrow \cos\theta \approx -0.08 \dots +0.17$).
- So sánh nhanh 3 hàm loss kinh điển:
  - **Triplet Loss (FaceNet 2015):** Khó chọn bộ ba `(Anchor, Positive, Negative)` (hard mining phức tạp, hội tụ chậm).
  - **CosFace (2018):** Trừ biên trực tiếp vào cosine: $\cos(\theta_{y_i}) - m$.
  - **ArcFace (2019):** Cộng biên trực tiếp vào góc: $\cos(\theta_{y_i} + m)$ — có biên hình học đồng đều nhất trên mặt cầu đơn vị, hiện là tiêu chuẩn công nghiệp cho nhận diện khuôn mặt.

### 2.3. Giải phẫu vụ "Mặt bạn vs Donald Trump = 69%" và lỗi nghiệp vụ ẩn sau nó

Hãy xem đúng con số đang nằm trong code của bạn:
- Trong [BiometricMath.java](file:///d:/Study/Project_HKDN/iris-aegis-web/backend/src/main/java/vn/iriaegis/biometrics/BiometricMath.java#L6-L11):
  - `DIMENSIONS = 192` (`mobile_face_net.tflite` 5.2 MB)
  - `MATCH_THRESHOLD = 0.75`
  - **`DUPLICATE_ENROLL_THRESHOLD = 0.65`** ← **ĐỌC KỸ DÒNG NÀY!**
  - `PROXY_CHECKIN_THRESHOLD = 0.72`
- Thực nghiệm của bạn: Ảnh webcam khuôn mặt Việt Nam vs ảnh chân dung Donald Trump cho **raw cosine = `0.69`**.
  1. **Tại sao lại `0.69`?** Góc giữa 2 vector là $\arccos(0.69) \approx 46.4^\circ$. Do `mobile_face_net.tflite` (192-D) bị **Anisotropy** (tất cả khuôn mặt người co vào một hình nón hẹp trên $S^{191}$) cộng thêm **thiếu 5-point alignment**, tâm phân phối Impostor bị kéo lên tận `~0.50–0.65` thay vì nằm quanh `0.05`.
  2. **Hậu quả nghiêm trọng trực tiếp vào logic app:**
     - Vì `0.69 >= DUPLICATE_ENROLL_THRESHOLD (0.65)`, nếu sinh viên A đã đăng ký ảnh Trump, rồi **bạn đăng ký chính mặt thật của mình cho sinh viên B**, backend sẽ **CHẶN OAN BẠN với lỗi `409 DUPLICATE_FACE`** vì tưởng mặt bạn trùng với Trump!
     - Và khoảng hở giữa Impostor (`0.69`) và ngưỡng điểm danh (`0.75`) chỉ vỏn vẹn **`0.06`** — quá hẹp để an toàn cho lớp đông người.
  3. **Khi chuyển sang 5-point Alignment + ArcFace 512-D (`w600k_mbf` / `w600k_r50`):**
     - Phân phối **Impostor** (người khác nhau) rơi về khoảng **`-0.05` đến `+0.20`** (bạn vs Donald Trump thường chỉ `~0.02 – 0.14`).
     - Phân phối **Genuine** (cùng 1 người, kể cả ảnh thẻ vs webcam khác ánh sáng) nằm ở **`0.45` đến `0.85`**.
     - **Khoảng tách biệt (Separability / $d'$) tăng gấp nhiều lần**, ngưỡng đề xuất quanh `0.38 – 0.45` (sẽ chốt chính xác bằng đường cong ROC/DET ở Chặng AI-2, không đoán mò!).

### 2.4. Score Calibration — Biến Cosine thành Xác suất có ý nghĩa thật

Hiển thị `Math.round(cosine * 100) + "%"` ra UI là sai bản chất: trên ArcFace 512-D, cùng 1 người chụp góc khác nhau có thể ra `cosine = 0.58` — nếu in `"độ tương đồng 58%"`, giảng viên sẽ hoảng hốt nghĩ "sao giống có 58% mà vẫn cho qua?!" dù thực tế ở ArcFace 512-D, `0.58` đồng nghĩa **xác suất cùng một người > 99.9%**!

**Cách làm chuẩn (Platt Scaling / Logistic Calibration):**
Trên tập validation (gồm $M$ cặp Genuine nhãn $y=1$ và Impostor nhãn $y=0$, **tách biệt hoàn toàn theo người** với tập test), fit mô hình Logistic 1 biến:
$$P(y = 1 \mid s) = \sigma(a \cdot s + b) = \frac{1}{1 + e^{-(a \cdot s + b)}}$$
Ví dụ với ArcFace 512-D (sau khi fit ra khoảng $a \approx 18, b \approx -6.8$, điểm 50% nằm ở $s_0 = 0.38$):
- Bạn vs Trump: `raw_cosine = 0.10` → `calibrated_confidence = 0.6%` (nhìn phát hiểu ngay hoàn toàn khác người!).
- Khác người hơi giống nét: `raw_cosine = 0.25` → `calibrated_confidence = 8.8%` (từ chối rõ ràng).
- Cùng 1 người (ảnh thẻ vs webcam): `raw_cosine = 0.58` → `calibrated_confidence = 97.4%` (tin cậy cao!).
- Cùng 1 người (2 phiên webcam): `raw_cosine = 0.75` → `calibrated_confidence = 99.9%`.

*Lưu ý kỹ thuật:* **DB và log audit luôn lưu `raw_cosine`** (để so sánh thuật toán và thay đổi ngưỡng mà không mất dữ liệu gốc), còn UI hiển thị `calibrated_confidence` (hoặc nhãn tin cậy kèm `raw_cosine` trong chế độ diagnostics).

---

## Chương 3. Thống kê Sinh trắc học & Đánh giá Khoa học (NIST FRTE & ISO/IEC 30107-3)

### 3.1. Xác minh 1:1 (Verification) — Các chỉ số bắt buộc phải thuộc lòng

Cho ngưỡng quyết định $\tau$: nếu $s \ge \tau$ hệ thống kết luận **Match**, ngược lại **Non-Match**.
- **FMR (False Match Rate — hay gọi là FAR):**
  $$\text{FMR}(\tau) = \frac{\text{Số cặp Impostor có } s \ge \tau}{\text{Tổng số cặp Impostor}}$$
  *(Rủi ro an ninh: kẻ gian điểm danh hộ thành công.)*
- **FNMR (False Non-Match Rate — hay gọi là FRR):**
  $$\text{FNMR}(\tau) = \frac{\text{Số cặp Genuine có } s < \tau}{\text{Tổng số cặp Genuine}}$$
  *(Rủi ro trải nghiệm: sinh viên thật bị từ chối.)*
- **TAR (True Accept Rate):** $\text{TAR}(\tau) = 1 - \text{FNMR}(\tau)$.
- **EER (Equal Error Rate):** Giá trị lỗi tại ngưỡng $\tau^*$ sao cho $\text{FMR}(\tau^*) = \text{FNMR}(\tau^*)$.
- **Chuẩn báo cáo (NIST FRTE):** Chọn điểm vận hành theo **ngân sách bảo mật (target FMR)** rồi báo **TAR** (hoặc **FNMR**) tại đó — ví dụ: `TAR @ FMR = 1e-3` (cho phép nhận nhầm tối đa 1/1.000 lượt người lạ) hoặc `TAR @ FMR = 1e-4`.
- **ROC vs DET Curve:**
  - **ROC:** Trục hoành `FMR` (thường dùng thang `log10` vì vùng quan trọng nằm ở $10^{-4} \dots 10^{-1}$), trục tung `TAR`.
  - **DET (Detection Error Tradeoff):** Trục hoành `FMR`, trục tung `FNMR` đều vẽ trên thang phân vị phân phối chuẩn ($\Phi^{-1}$). Đường DET càng gần góc dưới-trái càng tốt, dễ so sánh 2 model mạnh sát nhau hơn ROC!

### 3.2. Nhận diện 1:N (Kiosk) — Bẫy xác suất Union Bound mà 90% Dev bị dính

Giả sử hệ thống 1:1 của bạn có $\text{FMR} = 0.001$ (0.1% — nghe rất an toàn!). Khi đem nguyên ngưỡng đó sang **Kiosk 1:N** (so 1 ảnh người lạ với toàn bộ $N$ sinh viên trong lớp, độc lập xấp xỉ):
$$\text{FPIR}(N) = 1 - (1 - \text{FMR})^N$$

Hãy nhìn bảng số thực tế tính ra:

| Sĩ số lớp $N$ | Nếu $\text{FMR}_{1:1} = 10^{-2}$ (1%) | Nếu $\text{FMR}_{1:1} = 10^{-3}$ (0.1%) | Nếu $\text{FMR}_{1:1} = 10^{-4}$ (0.01%) |
|---:|---:|---:|---:|
| $N = 10$ | **9.6%** bị nhận nhầm | 1.0% | 0.10% |
| $N = 50$ | **39.5%** bị nhận nhầm | 4.9% | 0.50% |
| $N = 100$ | **63.4%** bị nhận nhầm | **9.5%** | 1.00% |
| $N = 500$ | **99.3%** bị nhận nhầm | **39.4%** | 4.88% |
| $N = 1000$ | **99.996%** | **63.2%** | **9.52%** |

**2 nguyên tắc thiết kế Kiosk 1:N rút ra từ bảng trên:**
1. **Ngưỡng 1:N phải chặt hơn ngưỡng 1:1** (tăng theo $\log N$ để giữ $\text{FPIR} \le 1\%$).
2. **Margin Gap (`top1 - top2 >= MIN_IDENTIFY_MARGIN`):** Nếu ảnh khớp SV A `0.51` và SV B `0.49` (chênh chỉ `0.02`), hệ thống từ chối nhận diện tự động và chuyển sang xác minh 1:1 chọn tên thay vì đoán liều.

### 3.3. Chống giả mạo (PAD — Chuẩn ISO/IEC 30107-3)

Đừng dùng chữ "Accuracy 95%" cho Anti-Spoofing! Chuẩn quốc tế **ISO/IEC 30107-3** định nghĩa đúng 3 chỉ số:
- **APCER (Attack Presentation Classification Error Rate):** Với mỗi loại tấn công $\text{PAI}_k$ (ví dụ: in giấy `print`, chiếu màn hình điện thoại `replay`, cắt ảnh `cutout`), tính tỷ lệ mẫu giả bị phân loại nhầm là **REAL**:
  $$\text{APCER} = \max_{k} \text{APCER}_{\text{PAI}_k}$$
  *(Tại sao lấy `max` mà không lấy trung bình? Vì kẻ tấn công sẽ luôn chọn đúng kiểu tấn công yếu nhất của hệ thống!)*
- **BPCER (Bona Fide Presentation Classification Error Rate):** Tỷ lệ người thật bị phân loại nhầm là **FAKE**.
- **ACER:** $\text{ACER} = \frac{\text{APCER} + \text{BPCER}}{2}$.

**Tại sao cần Multi-scale Ensemble (`2.7x` + `4.0x`)?**
- Crop `2.7x` (`MiniFASNetV2`): nhìn gần kết cấu da, vân moiré pixel màn hình, phản xạ ánh sáng trên tròng mắt/da.
- Crop `4.0x` (`MiniFASNetV1SE`): nhìn rộng cả nền xung quanh để phát hiện **viền điện thoại, mép tờ giấy, ngón tay cầm ảnh**.
- Trung bình xác suất (`(p_2.7 + p_4.0) / 2`) giảm mạnh lỗi ở cả 2 kiểu tấn công.

### 3.4. Lỗi chí mạng nhất khi đánh giá AI: Data Leakage theo người

- **SAI (Image-level split):** Thu 1.000 frame của 10 sinh viên rồi dùng `train_test_split` ngẫu nhiên 80/20 → cùng 1 sinh viên nằm ở cả tập calibrate ngưỡng lẫn tập test → kết quả đẹp giả tạo (99.9%) nhưng ra thực tế sinh viên mới vào thì gãy!
- **ĐÚNG (Subject-disjoint split):** Chia **theo `person_id`** trước (ví dụ 70% người vào tập hiệu chỉnh ngưỡng, 30% người **chưa từng thấy bao giờ** vào tập test cuối). Trong mỗi người, ảnh enroll (phiên 1) luôn đối chiếu với ảnh verify ở **phiên 2 khác ngày/ánh sáng**.
- Với tập tự thu nhỏ (ví dụ 15–30 người), báo kèm **khoảng tin cậy Bootstrap 95% (lấy mẫu lại theo `person_id`)** để thể hiện sự trung thực khoa học — nhà tuyển dụng AI đánh giá cực cao điểm này!

---

## Chương 4. Computer Science: Vector Search & Thuật toán HNSW (`pgvector`)

### 4.1. Phân tích chi phí hệ thống của code hiện tại

Trong [BiometricVerification.java](file:///d:/Study/Project_HKDN/iris-aegis-web/backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java), mỗi lần Kiosk nhận diện 1:N hoặc kiểm tra trùng mặt toàn hệ thống:
1. PostgreSQL chạy `SELECT student_id, array_to_json(embedding)::text FROM student_face_embedding`.
2. Đổi toàn bộ $N$ mảng số thực thành chuỗi JSON text (tốn ~10× băng thông so với binary!).
3. Truyền qua mạng sang JVM → Jackson parse thành `float[]` → tạo rác cho Garbage Collector.
4. Vòng lặp Java tính $N$ phép tích vô hướng: độ phức tạp **$O(N \cdot d)$**.

Ước tính nhanh với $d = 512$ (`float32` = 4 bytes → 2 KB/vector binary, ~5.5 KB/vector JSON text):
- $N = 100$ sinh viên: ~550 KB text, < 5 ms (chấp nhận được).
- $N = 50.000$ sinh viên toàn trường: **~275 MB JSON text kéo qua mạng cho MỖI lượt đăng ký mặt** → OOM / timeout ngay lập tức!

### 4.2. Đẳng thức hình học trên siêu cầu đơn vị (Câu hỏi phỏng vấn CS cực hay)

Khi mọi embedding đã chuẩn hóa $L_2$ ($\|a\|_2 = \|b\|_2 = 1$):
$$\|a - b\|_2^2 = (a - b)^T(a - b) = \|a\|_2^2 + \|b\|_2^2 - 2\langle a, b\rangle = 2 - 2\cos(a, b)$$
**Hệ quả:** Trên tập vector đơn vị, tìm Top-$K$ gần nhất theo **Euclidean ($L_2$)**, **Cosine Distance (`<=>`)** và **Negative Inner Product (`<#>`)** cho ra **thứ tự y hệt nhau**! Trong `pgvector`, dùng toán tử `<=>` (`vector_cosine_ops`) tính `1 - (embedding <=> $1::vector)` trực tiếp trong C/SIMD ngay tại PostgreSQL mà không kéo mảng nào về JVM.

### 4.3. Giải phẫu nội bộ thuật toán HNSW (Malkov & Yashunin, IEEE TPAMI 2018)

Nếu bạn đã biết **Skip List** (danh sách nhảy 1 chiều), hãy tưởng tượng **HNSW là Skip List mở rộng lên đồ thị đa chiều**:
- **Cấu trúc nhiều tầng (Hierarchical Layers):**
  - Tầng đáy (`Layer 0`) chứa **toàn bộ $N$ vector** nối với láng giềng gần nhất.
  - Mỗi tầng trên (`Layer 1, 2, ..., L`) chỉ giữ lại một tập con thưa dần theo xác suất hàm mũ $P(\text{layer } l) \propto e^{-l / m_L}$ (tầng cao nhất chỉ có vài node như "xa lộ cao tốc").
- **Thuật toán tìm kiếm (2 pha):**
  1. **Pha 1 (Layer $L \to 1$):** Bắt đầu từ entry point ở tầng đỉnh, dùng **Greedy Search (`ef = 1`)** nhảy sang láng giềng gần vector truy vấn nhất cho đến cực tiểu địa phương rồi hạ xuống tầng dưới.
  2. **Pha 2 (Layer $0$):** Dùng **Beam Search** giữ danh sách ứng viên rộng `ef_search` (ví dụ 40–100) để quét chính xác vùng lân cận và trả về Top-$K$.
- **Độ phức tạp truy vấn:** **$O(\log N)$** thay vì $O(N)$, với độ chính xác **Recall@10 > 99%**.
- **3 tham số chỉnh hiệu năng trong `pgvector`:**
  - `m` (mặc định 16): số cạnh tối đa mỗi node. Tăng `m` → recall cao hơn trên không gian 512-D, tốn nhiều RAM index hơn.
  - `ef_construction` (mặc định 64): độ rộng beam khi xây index. Tăng → chất lượng đồ thị tốt hơn, tốc độ INSERT chậm hơn.
  - `ef_search` (mặc định 40, chỉnh lúc chạy bằng `SET LOCAL hnsw.ef_search = 64`): trade-off trực tiếp giữa latency và recall.

| Phương pháp | Độ phức tạp | Recall | RAM | Khi nào chọn? |
|---|---:|---:|---:|---|
| Exact Scan (`ORDER BY <=>`) | $O(N \cdot d)$ | 100% | Thấp | $N < 5.000$ |
| `pgvector` IVFFlat | $O(\sqrt{N} \cdot d)$ | 90–98% | Thấp | Cần build index nhanh, dữ liệu tĩnh |
| **`pgvector` HNSW** | **$O(\log N \cdot d)$** | **98–99.9%** | Trung bình | **Production realtime 1:N ($N \ge 5.000$), thêm/sửa liên tục** |

---

## Chương 5. ML Systems, Concurrency & Tối ưu Suy luận (ONNX Runtime + Quantization)

### 5.1. Hai nút cổ chai hệ thống trong `ai/pipeline.py` hiện tại

1. **Global Lock làm mất song song:**
   [ai/pipeline.py](file:///d:/Study/Project_HKDN/iris-aegis-web/ai/pipeline.py#L122-L128) bọc `self._tflite_lock` và `self._landmarker_lock` quanh mọi lời gọi inference. Khi 30 sinh viên cùng quét QR trong 20 giây đầu giờ học, các request phải xếp hàng **1-by-1**, đẩy **P99 latency** tăng vọt theo tuyến tính số người dùng đồng thời!
2. **Hai ML Runtime nặng chạy song song:**
   Container `ai` đang cài cả `torch` (PyTorch CPU ~700 MB chỉ để chạy mỗi `MiniFASNetV2` 1.8 MB!) lẫn `ai-edge-litert` (TFLite) lẫn `mediapipe` → phình Docker image và tốn RAM.

### 5.2. Thống nhất sang ONNX Runtime (ORT) & Threading

- **ONNX (Open Neural Network Exchange):** Định dạng đồ thị tính toán chuẩn mở. Ta export `MiniFASNetV2 (.pth)` → `.onnx` và dùng `ArcFace (.onnx)` → **bỏ hẳn PyTorch khỏi container production**, giảm Docker image & RAM khởi động xuống chỉ còn vài trăm MB!
- **Graph Optimizations của ORT:** Khi nạp model (`GraphOptimizationLevel.ORT_ENABLE_ALL`), ORT tự động gộp `Conv2d + BatchNorm + PReLU` thành một toán tử hợp nhất (Operator Fusion), loại bỏ node thừa và chọn kernel SIMD tối ưu (AVX2 / AVX-512 / NEON).
- **Concurrency & Thread Tuning (rất giống cấu hình Tomcat + HikariCP!):**
  - `onnxruntime.InferenceSession.run()` là **thread-safe** (giải phóng Python GIL trong lúc chạy C++ engine!).
  - **`intra_op_num_threads`:** số luồng chia nhỏ *bên trong 1 toán tử* (nhân ma trận) cho 1 request.
  - **`inter_op_num_threads`:** số luồng chạy song song các nhánh độc lập trong đồ thị.
  - **Quy tắc thực chiến trên server 4–8 core:** Nếu phục vụ nhiều request đồng thời (nhiều sinh viên quét QR), đặt `intra_op_num_threads = 2` (đừng để bằng max core kẻo các request tranh giành CPU gây context-switch!) và chạy pool bất đồng bộ với `asyncio.to_thread` + `ThreadPoolExecutor(max_workers=...)`!

### 5.3. Toán học của Quantization (FP32 → INT8)

Mỗi trọng số `float32` chiếm **32 bit (4 bytes)**. **INT8 Quantization** nén mỗi trọng số (và activation) về số nguyên 8 bit `int8` ($\in [-128, 127]$) theo phép ánh xạ tuyến tính:
$$q = \text{clamp}\!\left(\text{round}\!\left(\frac{x}{S}\right) + Z,\; -128,\; 127\right), \qquad \hat{x} = S \cdot (q - Z)$$
Trong đó:
- $S > 0$ (**Scale**): bước lượng tử hóa, ví dụ $S = \frac{x_{\max} - x_{\min}}{255}$.
- $Z \in \mathbb{Z}$ (**Zero-point**): giá trị nguyên đại diện cho số `0.0` thực (bắt buộc đúng chính xác để padding `0` trong Convolution không sinh sai số!).
- **Dynamic vs Static PTQ (Post-Training Quantization):**
  - **Dynamic INT8:** Trọng số nén tĩnh sang INT8, nhưng $S, Z$ của activation tính động lúc chạy — đơn giản, hợp với Transformer/MatMul, nhưng với CNN (nhiều Conv2d) ít tăng tốc hơn Static.
  - **Static INT8:** Chạy ~200–500 ảnh mặt thực qua tập **calibration** để ghi nhận dải phân phối activation của từng layer (MinMax hoặc tối thiểu hóa KL-Divergence) → toàn bộ phép tính `Conv2d` chạy bằng lệnh **INT8 SIMD (VNNI)** → giảm 4× dung lượng model, tăng tốc 1.5–3× trên CPU.
- **Kỷ luật bắt buộc của AI Engineer:** Sau khi nén INT8, **bắt buộc chạy lại bộ Evaluation Chặng AI-2** để đo $\Delta\text{EER}$ và $\Delta\text{TAR@FAR=1e-3}$. Chỉ giữ bản INT8 nếu sai lệch accuracy nằm trong ngân sách (ví dụ $\Delta\text{TAR} \le 0.3\%$).

### 5.4. Tại sao `ai/benchmark.py` hiện tại chưa đạt chuẩn & Cách đo đúng

- **Lỗi của [ai/benchmark.py](file:///d:/Study/Project_HKDN/iris-aegis-web/ai/benchmark.py#L24-L26) hiện tại:** Nó truyền ảnh nhiễu ngẫu nhiên (`rng.integers(30, 220)`) vào `detect_single_face()` → MediaPipe lập tức ném lỗi `NO_FACE` và bỏ qua toàn bộ bước trích 478 landmarks! Do đó con số `p50 18.8ms` hiện tại chưa đo đúng đường chạy thật có khuôn mặt.
- **Cách benchmark chuẩn Systems:**
  1. Dùng ảnh chân dung thật (hoặc ảnh mặt tổng hợp chuẩn có đầy đủ landmarks) xuyên qua **full pipeline** (Decode → Detect 478 landmarks → FQA → Umeyama Warp → PAD Ensemble → ArcFace 512-D).
  2. Đo riêng từng giai đoạn (**stage breakdown**) + đo **load test song song** ở concurrency `c = 1, 4, 8, 16`.
  3. Báo cáo đầy đủ: **P50 (median), P95, P99 (tail latency), Throughput (req/s), Peak RSS Memory (MB)**.

---

## Chương 6. Bảo mật Sinh trắc học & Tính nhất quán Hệ thống

### 6.1. Mô hình đe dọa (Threat Model) cho IriAegis

| Kịch bản tấn công | Cách kẻ gian khai thác | Biện pháp phòng thủ (hiện có & mục tiêu) |
|---|---|---|
| **Photo / Screen Spoofing** | Giơ ảnh thẻ hoặc ảnh trên điện thoại trước Kiosk / webcam | Multi-scale Passive PAD (`MiniFASNetV2 2.7` + `V1SE 4.0`) + Active Liveness |
| **API Replay Attack** | Ghi lại gói HTTP `/attendance/verify` hợp lệ hôm nay rồi gửi lại hôm sau | `attendance_verification_session` dùng 1 lần (TTL 90s) + **Server-issued Challenge Nonce** (Chặng AI-3: server chỉ định ngẫu nhiên hành động *nháy mắt / quay trái* gắn với session!) |
| **Duplicate Face Enrollment** | 1 người đăng ký cùng khuôn mặt cho 2 MSSV để điểm danh hộ | `pg_advisory_xact_lock` + kiểm tra 1:N `DUPLICATE_FACE` (đã có — sẽ chính xác vượt trội khi lên ArcFace 512-D!) |
| **Proxy Check-in** | Sinh viên A đứng trước máy điểm danh giùm B trong cùng buổi | Lưu `probe_embedding` trong `checkin_history` + chặn trùng mặt cùng môn/ngày (`PROXY_CHECKIN_DETECTED`) |
| **Database / Template Theft** | Lộ dump PostgreSQL chứa vector khuôn mặt | **Encryption at Rest** cho cột embedding/photo + tìm hiểu **Cancelable Biometrics** (BioHashing: chiếu vector $e$ qua ma trận trực giao sinh từ khóa bí mật của từng người để nếu lộ khóa có thể thu hồi và cấp template mới — điều mà khuôn mặt thật không đổi được!) |

---

## Chương 7. Lộ trình tự học thực chiến (4–6 tuần) & Câu hỏi Phỏng vấn kèm Đáp án mẫu

### 7.1. Kế hoạch tự ngâm cứu theo tuần (Song song với code Chặng AI-1 → AI-4)
- **Tuần 1 (CV Geometry & Alignment):** Học phép biến đổi tọa độ 2D (`Similarity` vs `Affine` vs `Homography`), `solvePnP`, tự code bài tập nhỏ căn chỉnh 5 điểm trên 5 ảnh nghiêng bằng OpenCV → **song song triển khai Chặng AI-1**.
  - *Tài liệu gốc:* S. Umeyama (1991), *"Least-Squares Estimation of Transformation Parameters Between Two Point Patterns"*; OpenCV Camera Calibration & 3D Reconstruction docs.
- **Tuần 2 (Deep Metric Learning):** Đọc paper gốc **ArcFace** (Deng et al., CVPR 2019 — chỉ cần đọc kỹ Section 1, 2, 3 và Hình 2/3 về hình học biên góc), hiểu Cosine Annealing / Feature Normalization / Platt Scaling.
- **Tuần 3 (Biometric Evaluation & PAD):** Đọc tổng quan **NIST FRTE 1:1** và chuẩn **ISO/IEC 30107-3**, tự vẽ biểu đồ Genuine/Impostor histogram + DET curve bằng `matplotlib` trên tập ảnh của Chặng AI-2 → **song song triển khai Chặng AI-2 & AI-3**.
- **Tuần 4 (Vector Search & ML Systems):** Đọc bài báo **HNSW** (Malkov & Yashunin, 2018 — Section 3 & 4) + tài liệu **ONNX Runtime Performance Tuning & Quantization** → **song song triển khai Chặng AI-4**.

### 7.2. 8 Câu hỏi Phỏng vấn AI Engineer / CS (kèm dàn ý trả lời mức Senior)

1. **Hỏi:** *Dự án của bạn từng gặp lỗi gì thú vị nhất về mặt AI và bạn giải quyết thế nào?*
   - **Trả lời mẫu:** Kể đúng câu chuyện thật của IriAegis: Ở baseline `MobileFaceNet` 192-D cắt bounding box thô, ảnh mặt thật của tôi đối sánh với ảnh Donald Trump vẫn ra raw cosine `0.69` — không chỉ gây hiểu nhầm UI mà còn kích hoạt nhầm luật chống đăng ký trùng mặt (`0.65`). Tôi chẩn đoán 3 nguyên nhân: thiếu 5-point Umeyama alignment, anisotropy của model nhẹ 192-D, và hiển thị raw cosine chưa calibrate. Sau khi triển khai Umeyama alignment + nâng cấp ArcFace 512-D ONNX + FQA + Platt calibration, Impostor score tụt xuống `< 0.15` và EER / TAR@FAR=1e-3 cải thiện rõ rệt (nêu số đo thật sau Chặng AI-2).
2. **Hỏi:** *Tại sao dùng Similarity Transform (4 DOF) để align mặt mà không dùng Full Affine (6 DOF)?*
   - **Trả lời mẫu:** Similarity chỉ xoay, tịnh tiến và scale đồng đều nên bảo toàn tỷ lệ hình học khuôn mặt (độ rộng gò má, tỷ lệ mũi-mắt). Full Affine có thành phần shear và scale không đều theo 2 trục, sẽ bóp méo hình học nhận diện.
3. **Hỏi:** *Giải thích hình học của ArcFace Loss so với Softmax truyền thống.*
   - **Trả lời mẫu:** Chuẩn hóa cả weight $W_j$ và feature $x_i$ lên siêu cầu đơn vị bán kính $s$, rồi cộng thêm góc phạt $m$ vào góc $\theta_{y_i}$ của lớp đúng. Điều này tạo ra khoảng đệm góc rõ ràng giữa các lớp, ép cụm cùng người thu hẹp lại và đẩy người khác nhau gần trực giao.
4. **Hỏi:** *Ngưỡng 1:1 đạt FAR = 0.1%, đưa thẳng sang Kiosk 1:N lớp 100 sinh viên có ổn không?*
   - **Trả lời mẫu:** Không. Theo Union Bound $\text{FPIR}(100) \approx 1 - (1 - 0.001)^{100} \approx 9.5\%$, gần 1/10 người lạ sẽ bị nhận nhầm thành ai đó trong lớp. Kiosk 1:N bắt buộc dùng ngưỡng chặt hơn (tăng theo $\log N$) kết hợp kiểm tra margin `top1 - top2`.
5. **Hỏi:** *Bạn chia tập train/val/test cho bài toán sinh trắc học như thế nào?*
   - **Trả lời mẫu:** Bắt buộc **subject-disjoint split** (tách theo `person_id`), không chia ngẫu nhiên theo ảnh để tránh data leakage. Các cặp Genuine trong tập test phải đến từ **cross-session** (ảnh đăng ký phiên 1 đối chiếu ảnh điểm danh phiên 2 khác ánh sáng/thiết bị).
6. **Hỏi:** *Tại sao dùng `pgvector` HNSW thay cho vòng `for` trong Java? Đẳng thức L2 vs Cosine trên vector đơn vị là gì?*
   - **Trả lời mẫu:** Vòng `for` trong Java là $O(N \cdot d)$ kèm chi phí serialize JSON và kéo toàn bộ vector qua mạng. HNSW đưa tìm kiếm về $O(\log N)$ theo đồ thị phân tầng kiểu Skip List với Recall > 99%. Trên vector đã chuẩn hóa $L_2$, $\|a-b\|_2^2 = 2 - 2\cos(a,b)$ nên thứ tự xếp hạng theo $L_2$, Inner Product và Cosine hoàn toàn tương đương.
7. **Hỏi:** *APCER, BPCER, ACER là gì? Tại sao APCER lấy `max` theo từng loại attack?*
   - **Trả lời mẫu:** APCER là tỷ lệ mẫu tấn công giả lọt qua, BPCER là tỷ lệ người thật bị từ chối nhầm, ACER là trung bình hai chỉ số theo chuẩn ISO/IEC 30107-3. APCER phải lấy `max` trên từng PAI (print, replay, mask) vì kẻ tấn công luôn khai thác mắt xích yếu nhất; lấy trung bình sẽ che giấu lỗ hổng ở 1 loại tấn công cụ thể.
8. **Hỏi:** *Khi bạn lượng tử hóa model xuống INT8 và tối ưu concurrency bằng ONNX Runtime, rủi ro lớn nhất là gì và bạn kiểm chứng ra sao?*
   - **Trả lời mẫu:** Rủi ro là sai số lượng tử hóa làm lệch nhẹ hướng vector embedding, khiến vùng đuôi phân phối Impostor dịch sang phải và làm tăng FAR dù trung bình nhìn có vẻ ổn. Do đó phải chạy lại toàn bộ benchmark ROC/DET/EER ở ngưỡng FAR mục tiêu ($10^{-3}, 10^{-4}$) và đo P50/P95/P99 latency ở concurrency cao (4/8/16) để kiểm tra cả độ chính xác lẫn tail latency.
