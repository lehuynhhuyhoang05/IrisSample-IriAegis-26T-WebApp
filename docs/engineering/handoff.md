# Bàn giao giữa người phát triển và coding agent

## Trạng thái ngày 28/11/2026

- Repo phát triển là `lehuynhhuyhoang05/IrisSample-IriAegis-26T-WebApp`, remote `origin`, nhánh làm việc hiện tại `feat/java-foundation` (tích hợp sau vào `HuyHoang`).
- **Đồ thị tri thức Graphify đã bật (`graphify-out/`):** Mọi AI agent (Antigravity, Claude Code, Cursor, Codex, Copilot...) có thể đọc [graphify-out/wiki/index.md](../../graphify-out/wiki/index.md) và [graphify-out/GRAPH_REPORT.md](../../graphify-out/GRAPH_REPORT.md) hoặc truy vấn `graphify-out/graph.json` để nắm kiến trúc toàn hệ thống trước khi đọc code thô.
- **Phần Full-Stack Dev & UI/UX cơ bản hoàn chỉnh (`f97d093`):**
  - Backend Java 25 + Spring Boot 4 + PostgreSQL 17 (V1–V13 migrations) đã audit logic nghiệp vụ (advisory lock chống đăng ký trùng mặt/điểm danh hộ, rate limit QR, phân quyền chặt, reset mật khẩu SV, đóng phiên khi xóa môn): **27/27 Java tests PASS**.
  - Frontend React 19 + Vite (Teacher/Admin Portal + Student Portal + Public QR + Kiosk 1:N), bảng màu nhận diện gốc IriAegis/IriTech, Phosphor duotone/fill icons, font tự đóng gói `Be Vietnam Pro`, bố cục Điểm danh 2 cột desktop, tự động thu gọn/chuẩn hóa ảnh chân dung > 5 MB/WebP client-side (`src/shared/prepare-photo.js`): **75/75 JS unit**, **12/12 Playwright UI (Desktop+Mobile)**, **4/4 Docker E2E (Chromium+WebKit)** PASS.
  - Docker Compose 5 service (`db`, `ai`, `backend`, `web`, `tunnel`) chạy healthy.
- **Trọng tâm giai đoạn tiếp theo — AI Engineering & Computer Science:** Xem lộ trình 4 chặng (**AI-1 → AI-4**) tại [ai-engineering.md](ai-engineering.md) và tài liệu tự học nền tảng tại [ai-cs-study-guide.md](ai-cs-study-guide.md). Bắt đầu ở **Chặng AI-1** (5-point Umeyama Alignment + ArcFace 512-D ONNX + Face Quality Gate + Score Calibration để khắc phục impostor overlap 69% trên baseline 192-D).

## Khởi động một phiên trên bất kỳ nền tảng nào

1. Chạy `git status -sb`, `git remote get-url origin`, `git log -4 --oneline`. Kiểm tra nhánh và thay đổi của người dùng. Khi máy mới chưa có mốc refactor, đối chiếu với chủ dự án về nhánh làm gốc.
2. Đọc [AGENTS.md](../../AGENTS.md), [ROADMAP.md](../../ROADMAP.md) và đúng một epic đang làm. Tra [SOURCE-MAP](SOURCE-MAP.md) khi cần tìm caller. Mã và test hiện tại là căn cứ cho hành vi thực tế. Roadmap mô tả đích; một mục được coi là đã giao khi có chứng cứ từ đúng môi trường.
3. Chọn playbook dưới đây theo tác vụ. Agent hỗ trợ Agent Skills có thể nạp `SKILL.md` theo cơ chế nền tảng. Với IDE hoặc model khác, chỉ rõ đường dẫn và yêu cầu đọc bằng Markdown thông thường. Mọi đường dẫn nguồn trong skill tính từ gốc repo. [Định dạng Agent Skills](https://agentskills.io/specification)
4. Trước khi kết phiên, cập nhật checkpoint dưới đây nếu trạng thái hạng mục đã đổi. Lưu kết luận lâu dài trong repo, giữ log đầy đủ ở artifact của lần chạy. Với một issue đang làm dở, ghi bước tái hiện và lệnh tiếp theo để agent kế tiếp bắt đầu ngay.

| Tác vụ | Playbook dùng chung |
|---|---|
| Nối màn hình với Java/PostgreSQL hoặc đổi hợp đồng | [Giao một lát cắt theo API](../../.agents/skills/iriaegis-contract-slice/SKILL.md) |
| Đánh giá chất lượng hoặc độ trễ camera, PAD, đối sánh | [Đánh giá AI](../../.agents/skills/iriaegis-ai-evaluation/SKILL.md) |
| Chuẩn bị release hoặc khôi phục | [Phát hành và kiểm tra phục hồi](../../.agents/skills/iriaegis-release/SKILL.md) |

### Mẫu giao việc cho phiên mới

> Đọc AGENTS.md và docs/engineering/handoff.md. Xử lý F01a theo docs/engineering/delivery.md. Xác định operation, caller, thay đổi nhỏ nhất và test trước khi sửa. Kết thúc bằng commit/nhánh nếu có, lệnh đã chạy, kết quả, thiếu bằng chứng nào và đầu việc tiếp theo.

### Checkpoint cho issue đang làm

| Hạng mục | Trạng thái | Bằng chứng hiện tại | Điểm bắt đầu tiếp theo |
|---|---|---|---|
| F01 | Đạt trên local | `cba0606`. Web đăng nhập bằng hai tài khoản, đọc đúng môn, tải lại phiên rồi đăng xuất qua API thật. PostgreSQL giữ dữ liệu qua lần backend khởi động lại. | Khi tích hợp nhánh, xác nhận workflow Java trên GitHub. |
| F02 | Đạt phạm vi API hiện có trên local | `069837d`. Tạo tài khoản theo quyền, đổi mật khẩu, thu hồi phiên, phục hồi với mail sender giả lập. Web thêm/sửa/xóa mềm môn. HTTP test xác nhận quyền sau khi đổi giảng viên. | Kiểm thử SMTP theo môi trường. Hợp đồng sửa hồ sơ/ảnh Admin và khởi tạo Super Admin ngoài chế độ demo cần chốt riêng. |
| F03 | Đạt trên local | Tạo, sửa, xóa mềm hồ sơ, đọc/tải ảnh có phân quyền, ghi danh và nhập CSV có trạng thái job. Migration V5–V7. Hồ sơ có giảng viên khác cùng phụ trách chỉ Super Admin được sửa hoặc xóa. | Tiếp tục F04. CSV môn học và tài khoản là phần mở rộng của hợp đồng nhập hàng loạt. |
| F04 | Đạt phạm vi điểm danh thủ công, báo cáo và email báo cáo trên local | Migration V8–V10. Điểm danh thủ công, kiểm tra ghi danh và quyền, retry cùng UUID, lịch sử, tổng hợp (loại SV xóa mềm khỏi số buổi), xuất CSV, xóa mềm lượt; CRUD người nhận email và job gửi báo cáo đính kèm CSV qua `GET /jobs/{id}`. | Kiểm thử SMTP thật theo môi trường. |
| A01 | Đã có dịch vụ `ai/` thống nhất và báo cáo baseline độ trễ | `ai/pipeline.py`, `ai/main.py`, `ai/benchmark.py`, `docs/engineering/ai-baseline-report.json`. Gộp `FaceLandmarker` + `MiniFASNetV2` (`0.108`) + `MobileFaceNet` 192 chiều (`0.75`). Pytest `6/6` đạt (gồm đối sánh ảnh mặt thật cùng/khác người và từ chối nhiều mặt); suy luận gộp p50 `18.8 ms`, p95 `20.34 ms` trên CPU XNNPACK. | Thu thêm phiên Safari iPhone vật lý khi mở rộng tập đánh giá PAD. |
| A02 | Đạt luồng đăng ký mẫu 192d và xác minh 1:1 gắn phiên điểm danh (đã chạy trực tiếp 3 tầng PG + AI + Java) | Migration `V11` + `vn.iriaegis.biometrics` + `ServerAttendancePage.jsx`. Đã xác minh trực tiếp 3 tầng (`PostgreSQL :5433` + `uvicorn ai.main:app :8000` + `Spring Boot :8080`): đăng ký mẫu `mobilefacenet-192d-v1`, từ chối ảnh người khác (`422 FACE_MISMATCH`, 50%), chấp nhận đúng người (`201 FACE_LIVENESS`, PAD `0.1962`, cosine `1.0000`), chặn dùng lại phiên (`409 SESSION_ALREADY_USED`). | Đã hoàn tất; chuyển sang P01. |
| R01 | Đạt trên Docker Desktop thật (4 container + diễn tập backup/restore) | `backend/Dockerfile`, `ai/Dockerfile` (`libegl1`/`libgles2`), `infra/web.Dockerfile`, `infra/nginx.conf`, `infra/compose.yaml` (healthcheck 4/4 service), `infra/scripts/{backup,restore}-db.{ps1,sh}`, `.github/workflows/docker-smoke.yml`. Đã chạy thật trên Docker 29.9.3 / Compose v5.7.1: 4 container `healthy`, xác minh 1:1 qua Nginx `:8081` (`422 FACE_MISMATCH` & `201 FACE_LIVENESS`), diễn tập `backup-db.ps1` (46.6 KB) → xóa `OPS101` (`404`) → `restore-db.ps1` khôi phục nguyên vẹn môn, mẫu 192d và check-in. | Xác nhận workflow `docker-smoke.yml` xanh trên GitHub Actions sau khi push bản vá `ai/Dockerfile`. |
| P01 | Chuẩn hóa định dạng frontend & sắp xếp tài liệu portfolio | Thêm `.editorconfig`, `.prettierrc.json`, `prettier` và `format:check` trong CI; tách toàn bộ JSX dồn dòng dài (`1.569` ký tự → đọc nhiều dòng chuẩn). Gom tài liệu gốc vào `docs/design/`, `docs/engineering/`, `docs/archive/`, viết lại `README.md` kèm sơ đồ kiến trúc và số liệu baseline AI. | Mở PR gộp `feat/java-foundation` → `HuyHoang` sau khi kiểm tra CI trên GitHub; thử Safari iPhone thật khi có thiết bị. |

Môi trường kiểm thử dùng Java 25.0.5.1, Python 3.10.22 (`ai/.venv`) và PostgreSQL 17.5 cục bộ trên Windows. Schema chạy đủ 11 migration (`V1`–`V11`), đạt **23/23** bài test Java (11 pure unit test cho `QueryParams`, `AuthRateLimiter`, `BiometricMath`, `SubjectInput`, `StudentCsv`/`CsvPayload`, `ReportEmailJobs.buildCsv` + 12 bài HTTP integration test tách theo 6 miền `AuthApiTest`, `SubjectApiTest`, `EnrollmentApiTest`, `AttendanceApiTest`, `BiometricApiTest`, `EmailReportApiTest`). Dịch vụ `ai/` đạt `6/6` pytest (p50 `18.8 ms` / p95 `20.34 ms`). Đã chuẩn hóa `PageResult<T>`, `QueryParams`, `RequestIdFilter` (`X-Request-Id` + MDC), catch-all `INTERNAL_ERROR`, `AuthRateLimiter`, bootstrap `SUPER_ADMIN` ngoài `demo` (`RootAdminBootstrap`), 3 ADR tại `docs/decisions/` và cài skill `ponytail` + `iriaegis-code-review`. Playwright `test:integration` đạt 4/4 bài qua Chromium và WebKit với Java thật. Frontend `lint`, `audit:api`, 70/70 unit test và `vite build` đều đạt.

Khi thay đổi trạng thái, ghi mã issue/PR, nhánh/SHA, file chính, quyết định mới, lệnh test + kết quả + môi trường, blocker và người xử lý. Ghi rõ phép thử chưa chạy. Chỉ nạp lịch sử dài khi một quyết định còn thiếu bằng chứng trong repo.

### Điểm dừng AI-1 (2026-12-01 — 5-pt Umeyama + FQA + ArcFace 512-D ONNX + Platt Calibration)

- **Nhánh:** `feat/java-foundation`
- **Model & Pipeline mới:** `arcface-w600k-mbf-512d` (`ai/models/w600k_mbf.onnx`, SHA-256 `9cc6e4a75f0e2bf0b1aed94578f144d15175f357bdc05e815e5c4a02b319eb4f`, 13.6 MB tải ngoài git qua `ai/scripts/download_models.py`), `onnxruntime==1.23.2`, căn chỉnh 5 điểm Umeyama (`ai/alignment.py`), cổng chất lượng khuôn mặt (`ai/quality.py` dùng inner ROI `[18:94, 18:94]` trả `FACE_BLURRY`, `FACE_POSE_EXTREME`, `FACE_POOR_LIGHTING`, `FACE_TOO_SMALL`), và hiệu chuẩn xác suất Platt (`ai/calibration.py`, `BiometricMath.calibratedConfidence` cho cả `arcface-w600k-mbf-512d` và `mobilefacenet-192d-v1`).
- **Database & Backend:** Flyway `V14__upgrade_embeddings_to_512d.sql` mở rộng `student_face_embedding` / `checkin_history.probe_embedding` sang `IN (192, 512)`, thêm `quality_score`, `quality_meta jsonb` và `face_confidence`; `BiometricVerification` + `Attendance` lưu và trả `face_confidence` (UI ưu tiên `face_confidence ?? face_similarity`), nâng ngưỡng matching 512-D lên `0.40` / duplicate `0.42` / proxy `0.45` / Kiosk margin `0.08`. `backend/Dockerfile` dùng mirror Maven Central GCS chính thức và `curl` để tránh `429 Too Many Requests`.
- **Ablation 3-tier (`ai/eval/ablation_ai1.py`):**
  - User Webcam vs Donald Trump (Impostor): Row 0 (`0.2912`) -> Row 1 (`0.1622`) -> Row 2 **`-0.0608`** (`0.0%` calibrated)
  - Admin Ref vs Donald Trump (Impostor): Row 0 (`0.0814`) -> Row 1 (`0.1656`) -> Row 2 **`-0.1134`** (`0.0%` calibrated)
  - User Webcam vs Admin Ref (Cross-Session Genuine): Row 0 (`0.5551`) -> Row 1 (`0.7290`) -> Row 2 **`0.5698`** (`95.5%` calibrated)
  - Admin Ref vs SuperAdmin Ref (Hand-Occluded Genuine): Row 0 (`0.5158`) -> Row 1 (`0.6778`) -> Row 2 **`0.6124`** (`97.9%` calibrated)
- **Kiểm chứng:** `ai/.venv` pytest `14/14` pass; backend `./mvnw.cmd test` trên PostgreSQL `iriaegis_test` (`V1`–`V14`) đạt `27/27` pass (`BiometricMathTest` + `BiometricApiTest` trên 512-D và `ClassroomV2ApiTest` giữ legacy 192-D); frontend `format:check`, `lint`, `audit:api`, `75/75` unit test, `vite build` pass; Docker Compose `5/5` container Healthy (`/liveness-api/health` xác nhận `arcface-w600k-mbf-512d` / `512`); Playwright `test:integration` `4/4` pass (Chromium + WebKit).
- **Lưu ý vận hành:** Sinh viên đã enroll vector `192-d` cũ cần chụp/upload lại ảnh chân dung một lần để sinh template `512-d` mới (tránh `EMBEDDING_MODEL_MISMATCH`). Chặng AI-2 (Evaluation harness & PR-AUC/DET) là bước tiếp theo.

### Điểm dừng AI-2 (2026-12-01 — Evaluation Harness 2 Track + LFW Benchmark + Platt Fit)

- **Nhánh:** `feat/java-foundation`
- **Harness & Dataset (`ai/eval/`):**
  - `dataset.py` (`load_manifest` 7 cột, `split_subject_disjoint` không trùng `person_id`, `load_lfw_official_pairs` cho `pairs.txt` & `pairsDevTrain`/`pairsDevTest`), `metrics.py` (tie-aware ROC/DET, `PR-AUC`, `EER`, `TAR@FAR`, subject/fold-clustered 95% Bootstrap CI, Newton-Raphson Platt Scaling, ECE/Brier, Open-Set 1:N `FNIR@FPIR`, ISO/IEC 30107-3 `APCER/BPCER/ACER`).
  - Loại trừ dữ liệu nặng khỏi Git/Docker/Graphify qua `.gitignore`, `.graphifyignore`, `.dockerignore` (`ai/eval/data/`, `ai/eval/.cache/`, `ai/models/*.onnx`); tách dependency vẽ biểu đồ vào `ai/requirements-eval.txt`.
- **Kết quả Track A (LFW 10.064 ảnh, `FTA = 6/10064 = 0.06%`):**
  - **6.000 cặp 1:1 (`pairs.txt`):** Baseline 192-D Raw `EER = 19.96%`, `TAR@1e-3 = 18.09%`, `10F-Acc = 79.98%` → MobileFaceNet + Umeyama `EER = 0.83%`, `TAR@1e-3 = 98.23%` → OpenCV SFace Apache-2.0 `EER = 0.57%`, `TAR@1e-3 = 99.20%` → **ArcFace `w600k_mbf` 512-D `EER = 0.43%`, `PR-AUC = 0.9995`, `TAR@1e-3 = 99.20%`, `10F-Acc = 99.62 ± 0.22%`, `d' = 6.28`**.
  - **Calibration (`DevTrain` n=2.194 -> held-out `DevTest` n=1.000):** `calibration.json` cập nhật Platt `a = 27.8417`, `b_deploy = -11.1367` (`tau = 0.40`, `FAR_test = 0.0%`, `TAR_test = 96.4%`), **ECE `0.1974 → 0.0060`**, **Brier `0.0815 → 0.0057`**.
  - **1:N Open-Set (`N=500` + 500 non-mated):** Baseline Raw `Rank-1 = 28.8%` / `FNIR@1% = 95.6%` → ArcFace 512-D **`Rank-1 = 99.5%` / `FNIR@1% = 1.2%`** (`margin p50 = 0.388`).
- **Track B (`eval_pad.py`) & Báo cáo:** Hoàn thiện `docs/engineering/eval-report.md` + 5 biểu đồ tại `docs/engineering/figures/`; chạy `--local-sanity` trên mẫu cục bộ (`p50 = 32.06 ms`, `BPCER = 0.0`, FTA `1/3`). Cần thu thêm tập đa chủ thể có `print`/`screen_replay` thực tế trước khi chốt số `APCER/ACER` ở Chặng AI-3.

### Điểm dừng AI-3 (2026-12-01 — Multi-Scale ONNX PAD + Bỏ PyTorch + Signed Flash-Order Challenge)

- **Nhánh:** `feat/java-foundation`
- **Đồng bộ Calibration Java↔Python:** Cập nhật `BiometricMath.ARCFACE_512D` trong `BiometricMath.java` khớp `ai/models/calibration.json` (`plattA = 27.8417`, `plattB = -11.1367`).
- **AI-3.1 — Multi-Scale ONNX PAD Ensemble (`minifasnet-onnx-ensemble-2.7-4.0`):**
  - Export `MiniFASNetV2 (2.7x)` -> `ai/models/minifasnetv2_2.7_80x80.onnx` (`1,743,534` bytes, `max_prob_abs_diff = 5.96e-8`) và `MiniFASNetV1SE (4.0x)` -> `ai/models/minifasnetv1se_4.0_80x80.onnx` (`1,742,702` bytes, `max_prob_abs_diff = 4.17e-7`) qua `ai/scripts/export_pad_onnx.py`.
  - Gỡ hoàn toàn `torch` khỏi `ai/requirements-runtime.txt`, `ai/requirements.txt`, `ai/pipeline.py` (`ai/pad.py` thuần ONNX Runtime). Image `iriaegis-ai:latest` giảm từ **`2.57 GB` → `1.63 GB`** (`-0.94 GB` / `-36.6%`). Sanity `eval_pad --local-sanity`: `p50` giảm `32.06 ms → 16.45 ms`, `real_score` tăng `0.1572–0.3455` → `0.3854–0.4563`.
- **AI-3.2 — Server-Issued Signed Flash-Order Challenge (`RB` / `BR`):**
  - Flyway `V15__liveness_flash_challenges.sql` + `LivenessChallengeService` + `LivenessChallengeController` (`POST /api/v1/liveness/challenge`) phát nonce ký HMAC-SHA256 (`RB`/`BR`, TTL 90s, dùng 1 lần qua atomic `UPDATE ... WHERE consumed_at IS NULL`) gắn vào `/attendance/verify`, `/attendance/identify`, `/student/face` và `/checkin/qr`.
  - `src/liveness/flash-challenge.js`, `liveness-api.js`, `use-liveness-camera.js` và 4 màn hình upload giữ nguyên state machine nhóm 4 (`FlashSampler` mặc định `'RB'`), gửi chứng cứ khi có challenge từ server (`serverBound = true` khi khớp `observedOrder`).
- **Hạ tầng Vite & Kiểm chứng:** Phạm vi hóa `vite.config.js` (`optimizeDeps.entries: ['index.html']` + `server.watch.ignored`) để bỏ qua 13K+ ảnh LFW trong `ai/eval/data`; đạt **`24/24` pytest**, **`28/28` Maven JUnit (`V1..V15`)**, **`77/77` frontend unit test + `vite build`**, **`4/4` Playwright E2E** (28.8s) và Docker Compose `5/5` Healthy.

### Điểm dừng AI-4 (2026-12-01 — Siết AI-3 + `pgvector` HNSW + MediaPipe Pool + INT8 Quantization Study)

- **Nhánh:** `feat/java-foundation`
- **Siết cấu hình AI-3:** Bổ sung `iriaegis.biometrics.require-liveness-challenge` (`IRIAEGIS_REQUIRE_LIVENESS_CHALLENGE`, mặc định `false` để giữ tương thích test/API không camera, bật `true` ở production để trả `422 LIVENESS_CHALLENGE_REQUIRED` khi thiếu `liveness_challenge_id`), kèm `LivenessChallengeServiceTest`.
- **AI-4.1 & AI-4.2 (`pgvector` `0.8.7-pg17` HNSW):** Nâng cấp PostgreSQL lên `pgvector/pgvector:0.8.7-pg17` trong `infra/compose.yaml` (`mem_limit: 1024m`) và `.github/workflows/java-integration.yml`. Flyway `V16__pgvector_hnsw_index.sql` thêm cột `embedding_vec vector(512)` + backfill dữ liệu cũ + partial HNSW index (`vector_cosine_ops`, `m=16, ef_construction=64`). `BiometricVerification.java` dùng HNSW (`ef_search=64`, `hnsw.iterative_scan=relaxed_order`) cho `identifyAndRecord` và `assertNoDuplicateEnrollment` trên `512-D` (giữ fallback tuyến tính cho `192-D`). Benchmark `ai/eval/benchmark_pgvector.py` (`N = 100 / 10K / 100K`): ở `N=100K`, PG Exact Scan P50 `270.59 ms` → HNSW `ef=64` **P50 `9.82 ms` / P95 `14.66 ms`** (**nhanh hơn 27,5×**), ở `N=100` đạt `1.25 ms` / `Recall@10 = 1.000` (bộ test Kiosk HNSW & duplicate guard thêm vào `BiometricApiTest`).
- **AI-4.3 & AI-4.4 (MediaPipe Pool + INT8 QDQ + Real-Face Concurrency Benchmark):** Thay lock đơn lẻ trong `ai/pipeline.py` bằng pool `queue.Queue` (`IRIAEGIS_LANDMARKER_POOL_SIZE=4`), giúp tải thật 24 ảnh LFW tăng từ `83.02 → 105.88 RPS` (`C=8`, +27,5%) và `82.81 → 108.23 RPS` (`C=16`, +30,7%, P50 `173.87 → 119.01 ms`). Lượng tử hóa tĩnh INT8 QDQ (`ai/scripts/quantize_arcface_int8.py`) nén model `12.99 → 3.36 MB` (3,87×) với LFW 6.000-cặp `EER 0.4339% → 0.3672%` (`delta = -0.0667%`), nhưng đo thật trên CPU thử nghiệm chậm hơn `9.47 → 15.09 ms` do chi phí QDQ quanh DepthwiseConv2D nên **giữ FP32 làm runtime mặc định**. Xem chi tiết tại [systems-benchmark.md](systems-benchmark.md) và [figures/systems_benchmark.png](figures/systems_benchmark.png).
