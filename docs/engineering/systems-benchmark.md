# Systems & ML Scaling Benchmark Report (Chặng AI-4)

Báo cáo tổng hợp số liệu thực nghiệm về **mở rộng tìm kiếm vector 1:N (`pgvector` HNSW)**, **song song hóa `MediaPipe FaceLandmarker` Pool**, và **lượng tử hóa tĩnh INT8 QDQ trên `ArcFace w600k_mbf`**, đo trực tiếp trên môi trường máy phát triển cục bộ.

![IriAegis Systems & Concurrency Benchmark](figures/systems_benchmark.png)

---

## 1. Vector Search Scaling: `pgvector` `0.8.7` HNSW vs Exact Scan vs NumPy

- **Engine & Schema:** `pgvector/pgvector:0.8.7-pg17` (Docker `mem_limit: 1024m`, `cpus: 1.0`), Flyway `V16__pgvector_hnsw_index.sql` (`embedding_vec vector(512)`), index `HNSW (vector_cosine_ops)` với `m = 16`, `ef_construction = 64`.
- **Truy vấn sản xuất (`BiometricVerification.java`):** Với vector 512-D, backend đặt `SET LOCAL hnsw.ef_search = 64` và `SET LOCAL hnsw.iterative_scan = relaxed_order` trong transaction, truy vấn `ORDER BY fe.embedding_vec <=> cast(:probe AS vector) LIMIT 2` cho Kiosk 1:N (`identifyAndRecord`) và `LIMIT 1` cho chặn đăng ký trùng (`assertNoDuplicateEnrollment`), giữ nguyên linear scan fallback cho template `192-D` cũ.
- **Số liệu đo từ `ai/eval/benchmark_pgvector.py` (`ai/eval/results/systems_pgvector_benchmark.json`):**

| Quy mô $N$ (512-D) | PG Exact Scan P50 / P95 (ms) | In-Memory NumPy P50 (ms) | HNSW `ef=32` P50 / R@10 | HNSW `ef=64` P50 / P95 / R@10 | HNSW `ef=128` P50 / R@10 | Index Size / Build |
|---|---|---|---|---|---|---|
| **100** | 1.068 / 1.771 | 0.008 | 1.040 ms / 1.000 | **1.251 / 2.218 ms / 1.000** | 1.207 ms / 1.000 | 0.27 MB / 0.016 s |
| **10.000** | 21.162 / 26.968 | 0.525 | 2.557 ms / 0.492 | **3.688 / 6.881 ms / 0.619** | 5.496 ms / 0.771 | 26.05 MB / 6.39 s |
| **100.000** | 270.585 / 312.919 | 14.700 | 4.737 ms / 0.285 | **9.824 / 14.664 ms / 0.414** | 11.755 ms / 0.501 | 260.43 MB / 464.7 s |

### Phân tích trung thực về Recall@10 trên tập tổng hợp 100K

1. **Tốc độ mở rộng dưới tuyến tính ($O(\log N)$):** Khi $N$ tăng **1.000×** (từ `100` lên `100.000`), PG Exact Sequential Scan tăng **253×** (`1.068 ms → 270.585 ms`), trong khi `pgvector` HNSW `ef_search=64` chỉ tăng **7,85×** (`1.251 ms → 9.824 ms` P50, `14.664 ms` P95 — **nhanh hơn 27,5×** so với Exact Scan ở 100K vector) và chạy trọn vẹn dưới `1 GiB` RAM của container `db`.
2. **Lý do `Recall@10` tổng hợp giảm ở 10K–100K:** Trong script tổng hợp `benchmark_pgvector.py`, nhiễu Gaussian $\sigma = 0.08$ được cộng vào từng chiều của 512 chiều dẫn đến chuẩn kỳ vọng của nhiễu bằng $\sigma\sqrt{512} \approx 1.81 > 1.0$ (lớn hơn tín hiệu gốc), làm dữ liệu phân bố gần đẳng hướng trong không gian 512 chiều (curse of dimensionality). Ở quy mô lớp học thực (`N = 100`), HNSW đạt `Recall@10 = 1.000`. Nếu triển khai thực tế toàn trường `>= 10.000` sinh viên kết hợp truy vấn lọc `e.subject_id = :subject`, `hnsw.iterative_scan = relaxed_order` trong `pgvector 0.8.7` tiếp tục mở rộng đồ thị HNSW cho đến khi đủ hàng khớp môn học, và có thể nâng `ef_search = 128` (`5.5–11.8 ms`) khi cần biên recall chặt hơn.

---

## 2. INT8 Static Quantization (QDQ) trên LFW 6.000 cặp & Bất ngờ Phần cứng CPU

- **Phương pháp (`ai/scripts/quantize_arcface_int8.py`):** Tiền xử lý đồ thị bằng `quant_pre_process`, hiệu chuẩn tĩnh `quantize_static` (`QuantFormat.QDQ`, `activation=QUInt8`, `weight=QInt8`, `MinMax`) bằng **200 ảnh LFW thật căn chỉnh 5 điểm Umeyama** (`ai/eval/.cache/models/w600k_mbf_int8.onnx`), đánh giá đối chứng A/B trên cùng `5.993` cặp LFW hợp lệ (`7` cặp bị bỏ qua do FTA mặt) tại `ai/eval/results/int8_quantization_eval.json`.

| Chỉ số | FP32 (`w600k_mbf.onnx`) | INT8 QDQ (`w600k_mbf_int8.onnx`) | Chênh lệch / Đạt ngưỡng |
|---|---|---|---|
| **Kích thước file ONNX** | 12.99 MB | **3.36 MB** | **Giảm 3,87× (-74,1%)** |
| **LFW EER (%)** ↓ | 0.4339% | **0.3672%** | `-0.0667%` (Đạt cổng `|\Delta\text{EER}| <= 0.30%`) |
| **TAR @ FAR = 1e-3 (%)** ↑ | 99.199% | **99.232%** | +0.033% |
| **AUC-ROC** ↑ | 0.999326 | 0.999277 | -0.000049 (Mean cos drift `0.9501`) |
| **Single-crop ORT Latency P50 / P95 (ms)** ↓ | **9.467 / 13.043 ms** | 15.086 / 16.606 ms | **Chậm hơn 1,59×** trên CPU thử nghiệm |

### Kết luận kỹ thuật (Tại sao vẫn giữ FP32 mặc định trên x86 CPU)

Mặc dù lượng tử hóa tĩnh INT8 nén mô hình xuống còn **3,36 MB** mà vẫn giữ nguyên độ chính xác (`EER 0.3672%`, qua cổng $\Delta\text{EER} \le 0.3\%$), **MobileFaceNet (`w600k_mbf`)** phụ thuộc nhiều vào các lớp `DepthwiseConv2D` với chỉ ~0.44 GFLOPs. Trên CPU x86 chạy `onnxruntime CPUExecutionProvider` (không kích hoạt lệnh AVX-512 VNNI/ARM dotprod chuyên dụng), chi phí chèn cặp node `QuantizeLinear` / `DequantizeLinear` ở từng lớp depthwise lớn hơn phần tiết kiệm tính toán INT8 (`9.47 ms -> 15.09 ms`). Vì vậy:
- **Runtime mặc định (`iriaegis-ai`):** Giữ **FP32 `w600k_mbf.onnx`** để tối ưu độ trễ CPU (`P50 8.63 ms` embed crop, `25.27 ms` end-to-end).
- **Edge / Mobile / ARM NEON:** Sẵn sàng xuất mô hình **INT8 QDQ `3.36 MB`** khi cần giảm băng thông/RAM trên thiết bị nhúng có tập lệnh INT8 dot-product phần cứng.

---

## 3. Song song hóa MediaPipe `FaceLandmarker` Pool (`queue.Queue`) & Load Benchmark

- **Thay đổi mã nguồn:** Thay mutex toàn cục `self._landmarker_lock` trong [`ai/pipeline.py`](../../ai/pipeline.py) bằng pool bounded `queue.Queue` kích thước cấu hình qua `IRIAEGIS_LANDMARKER_POOL_SIZE` (mặc định `4`), mở rộng biến môi trường này trong [`infra/compose.yaml`](../../infra/compose.yaml), và chuẩn hóa helper `detect_all_faces_landmarks`.
- **Nâng cấp [`ai/benchmark.py`](../../ai/benchmark.py):** Thay ảnh nhiễu ngẫu nhiên (vốn gây `NO_FACE` và ghi sai nhãn key `embed_mobilefacenet_192d`) bằng **24 ảnh mặt thật từ LFW (`ai/eval/results/systems_inference_benchmark.json`)** qua luồng `verify_liveness_and_embed` hoàn chỉnh (`FaceLandmarker` + `MultiScaleOnnxPad 2.7x+4.0x` + `Umeyama` + `FQA` + `ArcFace 512-D`).

| Cấu hình | C=1 RPS / P50 / P95 | C=4 RPS / P50 / P95 | C=8 RPS / P50 / P95 | C=16 RPS / P50 / P95 |
|---|---|---|---|---|
| **Serialized Lock + FP32 (`pool=1`)** | 40.71 / 24.62 / 27.65 ms | 85.49 / 45.38 / 50.23 ms | 83.02 / 92.58 / 101.32 ms | 82.81 / 173.87 / 184.56 ms |
| **Pooled + FP32 (`pool=4`)** *(Production)* | 35.83 / 26.33 / 39.15 ms | **85.92 / 45.05 / 52.91 ms** | **105.88 / 67.60 / 90.02 ms** | **108.23 / 119.01 / 211.42 ms** |
| **Pooled + INT8 QDQ (`pool=4`)** | 30.87 / 32.29 / 34.88 ms | 83.39 / 44.47 / 57.19 ms | 94.44 / 80.16 / 94.35 ms | 102.53 / 126.72 / 218.82 ms |

- **Mức cải thiện thực tế từ `FaceLandmarker` Pool (`pool=4`, FP32):**
  - Tại đồng thời **8×** (`C=8`): Throughput tăng **+27,5%** (`83.02 → 105.88 RPS`), P50 giảm **-27,0%** (`92.58 → 67.60 ms`).
  - Tại đồng thời **16×** (`C=16`): Throughput tăng **+30,7%** (`82.81 → 108.23 RPS`), P50 giảm **-31,6%** (`173.87 → 119.01 ms`). Tại `C=16`, vài request đuôi chạm P95 `211.42 ms` do bão hòa lõi CPU toàn máy giữa MediaPipe XNNPACK + ONNX intra-op threads (`intra_op=2`).
