# Báo cáo Đánh giá Sinh trắc học 2 Track — Chặng AI-2 (IriAegis)

Báo cáo tổng hợp kết quả đánh giá định lượng cho pipeline nhận diện khuôn mặt và chống giả mạo của IriAegis qua bộ harness tái lập tại [ai/eval/](../../ai/eval/). Toàn bộ ảnh dữ liệu thô và cache vector nặng được loại trừ khỏi Git qua `.gitignore` và `.dockerignore`; chỉ lưu số đo JSON tại [ai/eval/results/](../../ai/eval/results/) và biểu đồ tại [docs/engineering/figures/](figures/).

---

## 1. Phạm vi & Thiết kế Thực nghiệm (Tuân thủ `iriaegis-ai-evaluation`)

- **Track A — Benchmark Công khai (LFW — Labeled Faces in the Wild):** Đo độ chính xác xác minh 1:1 (`pairs.txt`, 6.000 cặp chính thức, 10-fold cross-validation), tách nghiêm ngặt tập hiệu chuẩn -> tập kiểm chứng (`pairsDevTrain.txt` n=2.200 -> `pairsDevTest.txt` n=1.000, không trùng danh tính), và nhận diện mở 1:N (`N = 10..500` danh tính đăng ký + 500 danh tính lạ không nằm trong danh sách lớp).
- **Track B — Harness Thực tế Nội bộ (ISO/IEC 30107-3 PAD):** Cung cấp lược đồ CSV 7 cột ([track_b_manifest.example.csv](../../ai/eval/track_b_manifest.example.csv)), bộ chia tách không trùng người (`split_subject_disjoint`), công cụ đo `APCER / BPCER / ACER` kèm **95% subject-clustered Bootstrap CI**, và kiểm tra sanity trên ảnh bonafide cục bộ ngoài Git.
- **Định danh Artifact & SHA-256:**
  - `arcface-w600k-mbf-512d` (`w600k_mbf.onnx`, ONNX Runtime CPU): `9cc6e4a75f0e2bf0b1aed94578f144d15175f357bdc05e815e5c4a02b319eb4f` *(trọng số kế thừa từ InsightFace `buffalo_s`, Non-Commercial Research)*
  - `sface-128d` (`face_recognition_sface_2021dec.onnx`, OpenCV `FaceRecognizerSF`, **Apache-2.0**): `0ba9fbfa01b5270c96627c4ef784da859931e02f04419c829e83484087c34e79` *(trọng số kế thừa từ OpenCV Zoo để đối chứng thương mại mở)*
  - `mobilefacenet-192d` (`mobile_face_net.tflite`): `b67366e085ec9f6c2afb05c10397a46edeb823367abaec77f64f5ce946ac2847` *(baseline cũ)*
  - `minifasnetv2-2.7-80x80` (`2.7_80x80_MiniFASNetV2.pth`): `a5eb02e1843f19b5386b953cc4c9f011c3f985d0ee2bb9819eea9a142099bec0` *(PAD baseline)*
- **Đóng góp kỹ thuật mới của nhóm:** Lược đồ dữ liệu & splitter chống data leakage (`dataset.py`), phép căn chỉnh 5 điểm Umeyama (`alignment.py`), cổng FQA trên inner ROI (`quality.py`), công cụ tính ROC/DET/EER/FNIR@FPIR & subject-clustered Bootstrap (`metrics.py`), và bộ hiệu chuẩn hậu nghiệm Platt (`calibration.py`).

---

## 2. Track A — Kết quả Xác minh 1:1 (LFW Official 6,000 Pairs)

Pipeline MediaPipe FaceLandmarker quét **10.064 ảnh** duy nhất phục vụ cả hai bài toán 1:1 và 1:N:
- **Failure-to-Acquire (FTA):** `6 / 10.064` ảnh (`0.0596%`), do không phát hiện đủ kích thước/landmark khuôn mặt; **5.993 / 6.000** cặp hợp lệ (`7` cặp bị loại do FTA). Với ảnh báo chí nhiều người nền, bộ đánh giá chọn khuôn mặt gần tâm nhất (`812` ảnh) thay vì chặn `MULTIPLE_FACES` như Kiosk điểm danh.
- **Độ trễ CPU đơn luồng (ms / ảnh):** MediaPipe Landmarks `p50 = 26.70 ms` (`p95 = 90.41 ms`) · MobileFaceNet TFLite `p50 = 15.99 ms` (`p95 = 23.51 ms`) · OpenCV SFace `p50 = 17.20 ms` (`p95 = 31.00 ms`) · ArcFace `w600k_mbf` `p50 = 25.21 ms` (`p95 = 32.98 ms`).

| Cấu hình mô hình | AUC-ROC | PR-AUC | EER (95% CI) | TAR @ FAR = `1e-3` (95% CI) | TAR @ FAR = `1e-4` | 10-Fold CV Acc | $d'$ |
|---|---:|---:|---:|---:|---:|---:|---:|
| **MobileFaceNet 192-D Raw** *(Baseline)* | `0.8795` | `0.8942` | `19.96%` (`19.08%–20.61%`) | `18.09%` (`13.05%–24.88%`) | `13.85%` | `79.98 ± 1.23%` | `1.67` |
| **MobileFaceNet 192-D + 5-pt Umeyama** | `0.9995` | `0.9995` | `0.83%` (`0.47%–1.13%`) | `98.23%` (`97.47%–99.00%`) | `97.26%` | `99.27 ± 0.37%` | `5.66` |
| **OpenCV SFace 128-D + 5-pt Umeyama** *(Apache-2.0)* | `0.9993` | `0.9995` | `0.57%` (`0.27%–0.80%`) | **`99.20%`** (`98.73%–99.67%`) | **`99.17%`** | `99.50 ± 0.40%` | `5.98` |
| **ArcFace w600k_mbf 512-D + 5-pt Umeyama** *(Production)* | `0.9993` | `0.9995` | **`0.43%`** (`0.20%–0.67%`) | **`99.20%`** (`98.53%–99.70%`) | `98.60%` | **`99.62 ± 0.22%`** | **`6.28`** |

**Nhận xét chính từ số liệu:**
1. **5-point Umeyama alignment đóng góp bước nhảy lớn nhất:** Chỉ giữ nguyên backbone MobileNetV3 192-D cũ nhưng thêm căn chỉnh đồng dạng 5 điểm đã giảm `EER` từ **`19.96%` → `0.83%`** (giảm ~24 lần) và nâng `TAR @ FAR = 1e-3` từ **`18.09%` → `98.23%`**.
2. **ArcFace `w600k_mbf` 512-D tách phân phối sạch nhất:** Trung bình Impostor cosine giảm từ `0.306 ± 0.157` (baseline) về **`0.005 ± 0.066`**, trong khi Genuine đạt **`0.610 ± 0.119`** (`d'` tăng từ `1.67` lên **`6.28`**).
3. **Phương án thương mại mở (OpenCV SFace Apache-2.0):** Đạt **`99.20% TAR @ FAR = 1e-3`** và `EER = 0.57%` với vector chỉ `128-D` (nhẹ bộ nhớ hơn 4× so với 512-D). Đây là lựa chọn thay thế hợp pháp ngay lập tức nếu triển khai thương mại ngoài phạm vi nghiên cứu.

![ROC Curves LFW](figures/roc_verification_lfw.png)
![DET Curves LFW](figures/det_verification_lfw.png)
![Genuine vs Impostor Cosine Distributions](figures/score_distributions_lfw.png)

---

## 3. Khóa ngưỡng (Calibration -> Held-Out Test) & Hiệu chuẩn Platt

Quy trình tuân thủ chặt nguyên tắc tách dữ liệu: mọi tham số được fit trên **`pairsDevTrain.txt`** (`2.194` cặp hợp lệ, loại `6` FTA) rồi đánh giá **một lần không chỉnh sửa** trên **`pairsDevTest.txt`** (`1.000` cặp hợp lệ, `0` FTA, tập danh tính tách biệt):

- **Đánh giá ngưỡng khóa trên `DevTest`:**
  - Nếu khóa $\tau_{\text{FAR}=10^{-3}} = 0.2050$ trên `DevTrain` → khi áp lên `DevTest` đo được `FAR_test = 1.20%`, `TAR_test = 99.20%` (lệch nhẹ so với 0.1% do kích thước mẫu `DevTest` nhỏ).
  - Ngưỡng vận hành production đang chọn trong `BiometricMath.java` ($\tau = 0.40$, cao hơn $\tau_{\text{FAR}=10^{-4}} = 0.3155$ trên 6.000 cặp) đạt **`FAR_test = 0.00%`** (0/500 impostor bị lọt) và **`TAR_test = 96.40%`** trên `DevTest`.
- **Hiệu chuẩn hậu nghiệm Platt (`ai/models/calibration.json`):**
  - Fit từ `DevTrain`: `a = 27.8417`, `b_raw = -6.8366`; dịch điểm trung hòa 50% về ngưỡng vận hành $\tau = 0.40$ cho `b_deploy = -11.1367`.
  - Đo trên held-out `DevTest`:
    - **Expected Calibration Error (ECE):** giảm từ **`0.1974` → `0.0060`** (giảm ~33 lần).
    - **Brier Score:** giảm từ **`0.0815` → `0.0057`** (giảm ~14 lần).

![Platt Reliability Diagram](figures/platt_reliability_lfw.png)

---

## 4. Track A — Kết quả Nhận diện 1:N Kiosk & Ngưỡng Mở (`N = 10..500`)

Mỗi mức `N` chạy `5` trial ngẫu nhiên từ pool **1.660 danh tính có ≥ 2 ảnh** (1 ảnh enroll/người, các ảnh còn lại làm mated probe) cộng cố định **500 danh tính chỉ có 1 ảnh** làm non-mated stranger probe để đo **`FNIR @ FPIR = 1%`**:

| Mô hình | `N = 10` Rank-1 / FNIR@1% | `N = 100` Rank-1 / FNIR@1% | `N = 500` Rank-1 / FNIR@1% | Margin $s_1 - s_2$ (`N=500`, p10 / p50) |
|---|---:|---:|---:|---:|
| **MobileFaceNet 192-D Raw** *(Baseline)* | `70.3%` / `80.4%` | `45.0%` / `90.7%` | `28.8%` / `95.6%` | `0.004` / `0.028` |
| **MobileFaceNet 192-D + Umeyama** | `100.0%` / `1.8%` | `99.3%` / `3.4%` | `98.7%` / `6.3%` | `0.163` / `0.317` |
| **OpenCV SFace 128-D + Umeyama** | `100.0%` / **`0.0%`** | `99.5%` / `1.4%` | `99.2%` / `2.1%` | `0.194` / `0.331` |
| **ArcFace w600k_mbf 512-D** *(Production)* | **`100.0%`** / **`0.0%`** | **`99.8%`** / **`0.6%`** | **`99.5%`** / **`1.2%`** | **`0.244`** / **`0.388`** |

![1:N Identification Scaling LFW](figures/identification_cmc_fpir_lfw.png)

**Ý nghĩa với IriAegis Kiosk 1:N (`MIN_IDENTIFY_MARGIN = 0.08`):**
Ở quy mô **500 sinh viên** cùng lúc (~10 lớp ghép), ngay cả phân vị thấp `p10` của khoảng cách top-1 trừ top-2 trên ArcFace 512-D vẫn đạt **`0.244`**, gấp `3×` ngưỡng bảo vệ `0.08` — giải thích vì sao Kiosk tránh được tình trạng nhận nhầm giữa các sinh viên có nét tương đồng.

---

## 5. Track B — Harness ISO/IEC 30107-3 PAD & Kết quả Sanity Cục bộ

- Bộ công cụ [eval_pad.py](../../ai/eval/eval_pad.py) và manifest mẫu [track_b_manifest.example.csv](../../ai/eval/track_b_manifest.example.csv) đã sẵn sàng tính `APCER` theo loài tấn công (`print`, `screen_replay`), `BPCER`, `ACER`, `EER_pad` và 95% subject-clustered Bootstrap CI.
- **Kiểm chứng sanity trên ảnh bonafide cục bộ ngoài Git (`ai/eval/results/track_b_local_sanity.json`):**
  - Tổng ảnh: `3` (`webcam_ref`: `2`, `webcam_live`: `1`), **FTA = `1/3`** (`face-capture-latest.jpg` không chứa khuôn mặt rõ -> `NO_FACE`).
  - **Trước Chặng AI-3 (`2.7_80x80_MiniFASNetV2.pth` PyTorch single-scale):** Latency `p50 = 32.06 ms`, `p95 = 36.72 ms`, `BPCER = 0.0` ở `0.108`, điểm `real_score` nằm trong `0.1572 – 0.3455`.
  - **Sau Chặng AI-3 (`minifasnet-onnx-ensemble-2.7-4.0` thuần ONNX Runtime):** Dù chạy đồng thời **2 mô hình (`2.7×` + `4.0×`)**, latency giảm còn một nửa (**`p50 = 16.45 ms`**, **`p95 = 18.45 ms`**) và điểm bonafide tăng lên **`0.3854 – 0.4563`** (`mean = 0.4209`, `BPCER = 0.0`).
  - **Khoảng trống còn lại:** Hiện repo chưa thu đủ bộ ảnh đa chủ thể kèm tấn công in giấy (`print`) và phát lại màn hình (`screen_replay`) trên Safari iPhone, nên chưa công bố `APCER/ACER` nếu chưa chạy `eval_pad.py --manifest` trên dữ liệu thật.

### Lệnh tái lập toàn bộ benchmark
```powershell
# Track A (LFW + SFace ~220 MB, tải vào ai/eval/data & ai/eval/.cache ngoài Git)
.\ai\.venv\Scripts\python.exe -u -m ai.eval.download_lfw
.\ai\.venv\Scripts\python.exe -u -m ai.eval.extract_lfw
.\ai\.venv\Scripts\python.exe -u -m ai.eval.eval_verification --write-calibration
.\ai\.venv\Scripts\python.exe -u -m ai.eval.eval_identification

# Track B (sau khi thu dữ liệu thực tế theo track_b_manifest.example.csv)
.\ai\.venv\Scripts\python.exe -u -m ai.eval.eval_pad --manifest ai\eval\data\track_b\manifest.csv --output ai\eval\results\track_b_pad.json
```
