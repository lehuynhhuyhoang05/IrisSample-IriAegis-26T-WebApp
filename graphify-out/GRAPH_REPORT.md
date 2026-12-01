# Graph Report - iris-aegis-web  (2026-12-01)

## Corpus Check
- 296 files · ~172,715 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 26 file(s) not represented in the graph (top: .css 11, (none) 10, .csv 1)

## Summary
- 2256 nodes · 6918 edges · 115 communities (90 shown, 25 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 346 edges (avg confidence: 0.86)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `ff56cd1f`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Field
- ClassroomV2ApiTest.java
- DemoBackupPage.jsx
- Account
- SecurityConfig.java
- BiometricVerification
- quantize_arcface_int8.py
- uuid
- Thiết kế IriAegis Web
- EmailRecipients
- org.springframework.security.oauth2.jwt.Jwt
- Sessions
- spring
- ServerAttendancePage.jsx
- integration
- .upload
- Giáo trình Chuyên sâu AI Engineer & Computer Science cho Full-Stack Developer — Dự án IriAegis
- package.json
- numpy
- Module
- benchmark.py
- StudentPortal.jsx
- Button
- quality.yml
- server-fixture.js
- eval_pad.py
- docker-smoke.yml
- handoff.md
- StudentPortalService
- Báo cáo Đánh giá Sinh trắc học 2 Track — Chặng AI-2 (IriAegis)
- .invalid
- Liveness nhóm 4 — Chuyển toàn bộ luồng kiểm tra sang Web
- use-photo-camera.js
- StudentCsvJobs
- 2. Chi tiết Kế hoạch Triển khai 4 Chặng (Đã hiệu chỉnh thực tế)
- landmark-input.js
- icons.js
- openapi-contract.mjs
- Systems & ML Scaling Benchmark Report (Chặng AI-4)
- liveness-flow.test.js
- IriAegis Web — Quy chuẩn giao diện và hướng dẫn cho thành viên
- Vận hành bằng Docker Compose
- main.py
- compose.yaml
- main.jsx
- @playwright/test
- liveness.spec.js
- ClassSessions
- compose-smoke
- db
- Chương 2. Deep Metric Learning — Giải mã triệt để con số "69% giống Donald Trump"
- Liveness Web: phản xạ ánh sáng từ chối người thật trên iPhone
- FullLivenessCamera.jsx
- org.junit.jupiter.api.Test
- Đối chiếu Web với API nhóm 1
- Nhóm 5 → Nhóm 1: Chốt thông tin tích hợp API thật
- ai
- backend
- scripts
- options
- web
- environment
- Phần hợp đồng đã nối
- Rà soát UX và bản Web kết nối server
- README.md
- tunnel
- IriAegis — Hệ thống điểm danh sinh trắc học khuôn mặt
- prepare-photo.js
- LivenessStateMachine
- MutableClock
- Đối chiếu chức năng Android và Web
- healthcheck
- environment
- updates
- PasswordRecovery.java
- Chương 3. Thống kê Sinh trắc học & Đánh giá Khoa học (NIST FRTE & ISO/IEC 30107-3)
- ADR 0002: Hàng đợi tác vụ nền và điểm danh idempotent trên PostgreSQL
- .prettierrc.json
- IriAegis — Lộ trình phát triển cá nhân
- IriAegisApplication.java
- ADR 0001: Kiến trúc Vertical Slice với Spring Boot 4 và JdbcClient
- Ponytail
- numpy
- Môi trường và đường phát hành
- AbstractApiTest
- BiometricError
- .classSessionKiosk1ToNRotatingQrAndStudentPortalWorkEndToEnd
- ADR 0003: Xác minh danh tính 1:1 gắn phiên điểm danh và baseline MobileFaceNet 192 chiều
- Kiến trúc đích và nền code
- Kế hoạch giao sản phẩm
- HttpAiClient
- backup-db.sh script
- restore-db.sh script
- vn.iriaegis:iriaegis-backend
- extract_lfw.py
- BiometricPipeline
- Khởi động một phiên trên bất kỳ nền tảng nào
- IriAegis Model Card
- Quy tắc phát triển IriAegis
- liveness-support.test.js
- PortalRouter.jsx

## God Nodes (most connected - your core abstractions)
1. `Button()` - 80 edges
2. `ApiError` - 66 edges
3. `Account` - 64 edges
4. `Field()` - 57 edges
5. `useTask()` - 54 edges
6. `react` - 50 edges
7. `Sessions` - 49 edges
8. `Dialog()` - 47 edges
9. `PageHeader()` - 46 edges
10. `useServer()` - 37 edges

## Surprising Connections (you probably didn't know these)
- `Điểm dừng AI-3 (2026-12-01 — Multi-Scale ONNX PAD + Bỏ PyTorch + Signed Flash-Order Challenge)` --references--> `FlashSampler`  [INFERRED]
  docs/engineering/handoff.md → src/liveness/flash-challenge.js
- `Đặt tên và chọn vị trí` --references--> `useServerResource()`  [INFERRED]
  docs/engineering/SOURCE-MAP.md → src/server/api/use-server-resource.js
- `1. Phạm vi & Thiết kế Thực nghiệm (Tuân thủ `iriaegis-ai-evaluation`)` --references--> `split_subject_disjoint()`  [INFERRED]
  docs/engineering/eval-report.md → ai/eval/dataset.py
- `9. Lượt iPhone đạt trong file hỗ trợ số 3` --references--> `evaluateFlash()`  [INFERRED]
  docs/archive/BAO-CAO-LIVENESS-IOS.md → src/liveness/flash-challenge.js
- `Những gì xác nhận được` --references--> `evaluateFlash()`  [INFERRED]
  docs/archive/BAO-CAO-LIVENESS-IOS.md → src/liveness/flash-challenge.js

## Import Cycles
- None detected.

## Communities (115 total, 25 thin omitted)

### Community 0 - "Field"
Cohesion: 0.17
Nodes (44): react, changeMode(), queryString(), sortValue(), displayDate(), useServerResource(), ConnectionForm(), ServerAuthPage() (+36 more)

### Community 2 - "DemoBackupPage.jsx"
Cohesion: 0.16
Nodes (20): exportAttachment(), exportRows(), reportCSV(), decode(), decryptBackup(), encode(), encryptBackup(), keyFor() (+12 more)

### Community 3 - "Account"
Cohesion: 0.08
Nodes (12): Account, Accounts, Credential, Registration, LoginTokens, StudentPhotos, Students, Input (+4 more)

### Community 4 - "SecurityConfig.java"
Cohesion: 0.06
Nodes (5): PasswordConfig, SecurityConfig, CsvPayload, RequestIdFilter, StudentCsvAndPayloadTest

### Community 5 - "BiometricVerification"
Cohesion: 0.05
Nodes (27): Attendance, Input, Receipt, StudentTotal, Summary, WriteResult, AttendanceController, BiometricAttendanceController (+19 more)

### Community 6 - "quantize_arcface_int8.py"
Cohesion: 0.26
Nodes (7): _AlignedFaceReader, _detect_and_align(), _eval_pairs(), main(), _new_cpu_session(), _preprocess_aligned_bgr(), _run_embeddings_and_latency()

### Community 7 - "uuid"
Cohesion: 0.08
Nodes (3): Subjects, HealthController, QueryParams

### Community 8 - "Thiết kế IriAegis Web"
Cohesion: 0.22
Nodes (9): Bố cục điều hướng, Chuyển động tương tác, Kiểm tra, Màn điểm danh và form, Nguồn quy chuẩn, Nội dung và trạng thái, Thiết kế IriAegis Web, Trình bày camera cho người dùng (+1 more)

### Community 9 - "EmailRecipients"
Cohesion: 0.14
Nodes (11): EmailRecipients, Input, ListResponse, Recipient, EmailReportController, SendReportRequest, ReportEmailJobs, Accepted (+3 more)

### Community 10 - "org.springframework.security.oauth2.jwt.Jwt"
Cohesion: 0.08
Nodes (15): ClassSessionController, OpenRequest, AdminController, LivenessChallengeController, SubjectController, StudentController, EnrollmentRequest, ResetPasswordRequest (+7 more)

### Community 11 - "Sessions"
Cohesion: 0.05
Nodes (15): AuthController, LoginRequest, PasswordRequest, RefreshRequest, AuthRateLimiter, Bucket, PasswordChange, Sessions (+7 more)

### Community 12 - "spring"
Cohesion: 0.05
Nodes (37): base-url, jwt-key, reset-from, require-liveness-challenge, timeout-ms, password, url, username (+29 more)

### Community 13 - "ServerAttendancePage.jsx"
Cohesion: 0.08
Nodes (34): CameraCapture(), PhotoField(), resizePhoto(), unwrap(), API_PROFILE, attendanceBody(), changePasswordBody(), entityBody() (+26 more)

### Community 14 - "integration"
Cohesion: 0.06
Nodes (34): DATABASE_PASSWORD, IRIAEGIS_DEMO_PASSWORD, POSTGRES_DB, POSTGRES_PASSWORD, POSTGRES_USER, env, runs-on, services (+26 more)

### Community 16 - "Giáo trình Chuyên sâu AI Engineer & Computer Science cho Full-Stack Developer — Dự án IriAegis"
Cohesion: 0.10
Nodes (20): 1.1. Tại sao cắt bounding box (`ai/pipeline.py` hiện tại) phá hỏng độ chính xác?, 1.2. Toán học của 5-Point Similarity Transform (Thuật toán Umeyama 1991), 1.3. Face Quality Assessment (FQA) — Cổng lọc đầu vào trước khi chạy AI, 4.1. Phân tích chi phí hệ thống của code hiện tại, 4.2. Đẳng thức hình học trên siêu cầu đơn vị (Câu hỏi phỏng vấn CS cực hay), 4.3. Giải phẫu nội bộ thuật toán HNSW (Malkov & Yashunin, IEEE TPAMI 2018), 5.1. Hai nút cổ chai hệ thống trong `ai/pipeline.py` hiện tại, 5.2. Thống nhất sang ONNX Runtime (ORT) & Threading (+12 more)

### Community 17 - "package.json"
Cohesion: 0.09
Nodes (28): devDependencies, ajv@^8.20.0, ajv-formats@^3.0.1, eslint@^10.14.0, @eslint/js@^10.0.1, globals@^17.14.0, @playwright/test@^1.65.0, prettier@^3.10.1 (+20 more)

### Community 18 - "numpy"
Cohesion: 0.12
Nodes (27): load_lfw_official_pairs(), PairRecord, main(), _plot_platt_reliability(), _plot_roc_and_det(), _plot_score_distributions(), run_verification_benchmark(), _score_pairs() (+19 more)

### Community 19 - "Module"
Cohesion: 0.08
Nodes (20): Conv_block, Depth_Wise, Depth_Wise_SE, Flatten, L2Norm, Linear_block, MiniFASNet, MiniFASNetSE (+12 more)

### Community 20 - "benchmark.py"
Cohesion: 0.10
Nodes (15): main(), plot_systems_chart(), _process_rss_mb(), calibrate_similarity(), load_calibration_profiles(), benchmark_scale(), _connect(), _format_pgvector() (+7 more)

### Community 21 - "StudentPortal.jsx"
Cohesion: 0.07
Nodes (36): AppRouter(), PortalRouter, PublicCheckinPage, StudentPortal, appendLivenessChallenge(), ApiError, createApiClient(), refresh() (+28 more)

### Community 22 - "Button"
Cohesion: 0.11
Nodes (77): Filters(), useCourseFilter(), DemoAttendancePage(), credentials(), save(), DemoCheckinTool(), perform(), DemoHomePage() (+69 more)

### Community 23 - "quality.yml"
Cohesion: 0.08
Nodes (23): concurrency, cancel-in-progress, group, jobs, quality, name, on, merge_group (+15 more)

### Community 24 - "server-fixture.js"
Cohesion: 0.21
Nodes (10): dereference(), matchOperation(), requestErrors(), responseErrors(), validate(), attendance(), actor, fixture() (+2 more)

### Community 25 - "eval_pad.py"
Cohesion: 0.12
Nodes (16): build_verification_pairs(), _lfw_image_path(), load_manifest(), SampleRecord, split_subject_disjoint(), main(), _plot_identification(), run_identification_benchmark() (+8 more)

### Community 26 - "docker-smoke.yml"
Cohesion: 0.15
Nodes (11): concurrency, cancel-in-progress, group, name, on, pull_request, push, workflow_dispatch (+3 more)

### Community 27 - "handoff.md"
Cohesion: 0.17
Nodes (5): Bàn giao giữa người phát triển và coding agent, Trạng thái ngày 28/11/2026, Bản đồ source frontend, Nối backend Java, Đặt tên và chọn vị trí

### Community 28 - "StudentPortalService"
Cohesion: 0.32
Nodes (4): StudentPortalService, AttendanceItem, CourseProgress, Dashboard

### Community 29 - "Báo cáo Đánh giá Sinh trắc học 2 Track — Chặng AI-2 (IriAegis)"
Cohesion: 0.25
Nodes (7): 1. Phạm vi & Thiết kế Thực nghiệm (Tuân thủ `iriaegis-ai-evaluation`), 2. Track A — Kết quả Xác minh 1:1 (LFW Official 6,000 Pairs), 3. Khóa ngưỡng (Calibration -> Held-Out Test) & Hiệu chuẩn Platt, 4. Track A — Kết quả Nhận diện 1:N Kiosk & Ngưỡng Mở (`N = 10..500`), 5. Track B — Harness ISO/IEC 30107-3 PAD & Kết quả Sanity Cục bộ, Báo cáo Đánh giá Sinh trắc học 2 Track — Chặng AI-2 (IriAegis), Lệnh tái lập toàn bộ benchmark

### Community 30 - ".invalid"
Cohesion: 0.21
Nodes (3): Subject, SubjectInput, SubjectInputTest

### Community 31 - "Liveness nhóm 4 — Chuyển toàn bộ luồng kiểm tra sang Web"
Cohesion: 0.10
Nodes (19): 1. Bản đang dùng, 2. Luồng sử dụng, 3. Đối chiếu source Android → Web, 4. API MiniVision giữ nguyên, 5. Chạy và test bằng tay, 6. Kiểm thử và giới hạn thực tế, 7. Cập nhật nguồn nhóm 4 ngày 17/11/2026, Bản sửa báo nhầm “Chuyển động nhảy khung” (+11 more)

### Community 32 - "use-photo-camera.js"
Cohesion: 0.19
Nodes (13): @mediapipe/tasks-vision, getCoverCrop(), cameraError(), usePhotoCamera(), checkPhoto(), LIVENESS_BASE_URL, predictLiveness(), validateLivenessResult() (+5 more)

### Community 33 - "StudentCsvJobs"
Cohesion: 0.11
Nodes (8): StudentCsv, StudentCsvJobs, Accepted, Pending, Result, JobSource, JobView, Quyết định

### Community 34 - "2. Chi tiết Kế hoạch Triển khai 4 Chặng (Đã hiệu chỉnh thực tế)"
Cohesion: 0.15
Nodes (13): 1. Hiện trạng Baseline vs Kiến trúc Đích, 2. Chi tiết Kế hoạch Triển khai 4 Chặng (Đã hiệu chỉnh thực tế), 3. Ánh xạ Thành quả → CV / Portfolio (Chỉ điền số đo thật sau mỗi chặng), CHẶNG AI-1 — Độ chính xác Cốt lõi & Ablation Thực nghiệm (`69%` Impostor Overlap), CHẶNG AI-2 — Bộ Đánh giá Sinh trắc học 2 Track (`ai/eval/`) — Số liệu Thật cho CV, CHẶNG AI-3 — Multi-scale ONNX PAD + Signed Flash-Order Challenge Nonce, CHẶNG AI-4 — Computer Science & ML Systems (`pgvector` HNSW + Concurrency + INT8 Quantization), Danh sách hạng mục kỹ thuật (+5 more)

### Community 35 - "landmark-input.js"
Cohesion: 0.20
Nodes (11): detectionRegion(), detectVisibleFaces(), normalizeDetections(), overlap(), clamp(), eyeAspectRatio(), EyeCalibration, LANDMARK_MODEL (+3 more)

### Community 36 - "icons.js"
Cohesion: 0.06
Nodes (61): ComponentsExample(), Example(), colors, Foundation(), Guide(), items, Showcase(), courses (+53 more)

### Community 38 - "openapi-contract.mjs"
Cohesion: 0.24
Nodes (8): audit(), coverage, ajv, document, duplicates, operations, spec, validators

### Community 39 - "Systems & ML Scaling Benchmark Report (Chặng AI-4)"
Cohesion: 0.33
Nodes (6): 1. Vector Search Scaling: `pgvector` `0.8.7` HNSW vs Exact Scan vs NumPy, 2. INT8 Static Quantization (QDQ) trên LFW 6.000 cặp & Bất ngờ Phần cứng CPU, 3. Song song hóa MediaPipe `FaceLandmarker` Pool (`queue.Queue`) & Load Benchmark, Kết luận kỹ thuật (Tại sao vẫn giữ FP32 mặc định trên x86 CPU), Phân tích trung thực về Recall@10 trên tập tổng hợp 100K, Systems & ML Scaling Benchmark Report (Chặng AI-4)

### Community 40 - "liveness-flow.test.js"
Cohesion: 0.15
Nodes (8): checkFlashMetrics(), evaluateFlash(), FLASH_LIMITS, FLASH_PROFILE, FLASH_TIMING, FlashSampler, sampleRGB, samples

### Community 41 - "IriAegis Web — Quy chuẩn giao diện và hướng dẫn cho thành viên"
Cohesion: 0.12
Nodes (17): 1. Mở bộ mẫu, 2. Quyết định thiết kế, 3. Cấu trúc source giao diện, 4. Token dùng chung, 5. Cách dùng component, 6. Camera và trạng thái nghiệp vụ, 7. Responsive, bàn phím và nội dung, 8. Checklist tự kiểm tra trước PR (+9 more)

### Community 42 - "Vận hành bằng Docker Compose"
Cohesion: 0.33
Nodes (6): 1. Cấu hình biến môi trường, 2. Khởi chạy, 3. HTTPS / TLS thật cho camera trên điện thoại (iPhone Safari), 4. Sao lưu và khôi phục PostgreSQL, 5. Kiểm chứng, Vận hành bằng Docker Compose

### Community 43 - "main.py"
Cohesion: 0.22
Nodes (6): embed_face(), handle_biometric_error(), health(), predict_liveness(), verify_liveness_and_embed(), decode_image_bgr()

### Community 44 - "compose.yaml"
Cohesion: 0.12
Nodes (15): driver, driver, name, networks, app, data, services, volumes (+7 more)

### Community 45 - "main.jsx"
Cohesion: 0.13
Nodes (11): dependencies, @fontsource/be-vietnam-pro@^5.3.0, @mediapipe/tasks-vision@0.10.21, @phosphor-icons/react@^2.1.10, qrcode@^1.5.4, react@^19.0.0, react-dom@^19.0.0, @fontsource/be-vietnam-pro (+3 more)

### Community 47 - "liveness.spec.js"
Cohesion: 0.28
Nodes (6): completeActive(), fullCameraFixture(), startFull(), fake, real, real

### Community 48 - "ClassSessions"
Cohesion: 0.16
Nodes (7): ClassSessions, PublicSession, RecentCheckin, SessionRecord, SessionView, QrTotp, QrTotpTest

### Community 49 - "compose-smoke"
Cohesion: 0.14
Nodes (14): env, name, runs-on, steps, timeout-minutes, DATABASE_PASSWORD, IRIAEGIS_BOOTSTRAP_ADMIN_EMAIL, IRIAEGIS_BOOTSTRAP_ADMIN_PASSWORD (+6 more)

### Community 50 - "db"
Cohesion: 0.14
Nodes (14): cpus, environment, image, init, mem_limit, networks, ports, restart (+6 more)

### Community 51 - "Chương 2. Deep Metric Learning — Giải mã triệt để con số "69% giống Donald Trump""
Cohesion: 0.40
Nodes (5): 2.1. Từ Classification truyền thống đến Open-Set Metric Learning, 2.2. ArcFace Loss (Deng et al., CVPR 2019) hoạt động như thế nào?, 2.3. Giải phẫu vụ "Mặt bạn vs Donald Trump = 69%" và lỗi nghiệp vụ ẩn sau nó, 2.4. Score Calibration — Biến Cosine thành Xác suất có ý nghĩa thật, Chương 2. Deep Metric Learning — Giải mã triệt để con số "69% giống Donald Trump"

### Community 52 - "Liveness Web: phản xạ ánh sáng từ chối người thật trên iPhone"
Cohesion: 0.14
Nodes (13): 10. Lỗi kết nối Cloudflare sau bước chụp — 17/11/2026, 1. Hiện tượng và số đo, 2. Điều kiện đã biết và phần còn thiếu, 3. Giả thuyết cần kiểm tra, 4. Dữ liệu có thể thu ngay từ Web, 5. Hướng phối hợp nhóm 4, 6. Trạng thái thay đổi frontend, 7. Thu số đo khi giao diện không bật debug — 16/11/2026 (+5 more)

### Community 53 - "FullLivenessCamera.jsx"
Cohesion: 0.24
Nodes (8): PhotoCamera(), faceGuide(), isFaceInsideGuide(), FaceGuide(), FullLivenessCamera(), CameraOff, RefreshCcw, X

### Community 55 - "Đối chiếu Web với API nhóm 1"
Cohesion: 0.17
Nodes (12): 1. Kết quả, 2. Các phần thiếu / chưa khớp đã sửa, 3. Ma trận toàn bộ operation Web, 4. Có chức năng nào thừa không?, 5.1. Hai path bị khai báo trùng, 5.2. YAML và source backend cũ, 5.3. Các phần chưa có API, 5. Phần nhóm 1 cần chốt (+4 more)

### Community 56 - "Nhóm 5 → Nhóm 1: Chốt thông tin tích hợp API thật"
Cohesion: 0.17
Nodes (11): 1. Mục tiêu và tình trạng hiện tại, 2. Những thông tin cần bàn giao để bắt đầu kết nối, 3.1. Loại bỏ hai khai báo path trùng, 3.2. Giữ nhất quán với hợp đồng Web hiện có, 3. Các điểm cần thống nhất trong OpenAPI, 4. Các quy tắc nghiệp vụ cần xác nhận khi chạy thật, 5. Camera, ảnh và liveness: phần cần phối hợp thêm, 6. Những chức năng Android chưa có hợp đồng Web tương ứng (+3 more)

### Community 57 - "ai"
Cohesion: 0.15
Nodes (14): build, cpus, environment, init, mem_limit, networks, restart, security_opt (+6 more)

### Community 58 - "backend"
Cohesion: 0.17
Nodes (12): condition, cpus, depends_on, init, mem_limit, networks, restart, security_opt (+4 more)

### Community 59 - "scripts"
Cohesion: 0.17
Nodes (12): scripts, audit:api, build, dev, format, format:check, lint, preview (+4 more)

### Community 60 - "options"
Cohesion: 0.29
Nodes (11): logging, logging, logging, driver, options, max-file, max-size, logging (+3 more)

### Community 61 - "web"
Cohesion: 0.18
Nodes (11): condition, backend, web, cpus, depends_on, init, mem_limit, networks (+3 more)

### Community 62 - "environment"
Cohesion: 0.17
Nodes (12): environment, DATABASE_PASSWORD, DATABASE_URL, IRIAEGIS_AI_URL, IRIAEGIS_BOOTSTRAP_ADMIN_EMAIL, IRIAEGIS_BOOTSTRAP_ADMIN_PASSWORD, IRIAEGIS_DEMO_PASSWORD, IRIAEGIS_FORWARD_HEADERS (+4 more)

### Community 64 - "Phần hợp đồng đã nối"
Cohesion: 0.20
Nodes (9): Backend IriAegis, Chạy local, Email đặt lại mật khẩu, Người nhận và gửi email báo cáo, Nhập CSV sinh viên, Phần hợp đồng đã nối, Điểm danh thủ công và báo cáo, Đăng ký mẫu khuôn mặt và xác minh 1:1 (A01/A02) (+1 more)

### Community 65 - "Rà soát UX và bản Web kết nối server"
Cohesion: 0.22
Nodes (9): 1. Kết luận về trải nghiệm trước khi sửa, 2. Rà soát theo nhóm tác vụ, 3. Hai chế độ dữ liệu, 4. Các API đã có phía frontend, 5. Chạy và thay địa chỉ server, 6. Các điểm nhóm 1 cần chuẩn hóa, 7. Bản đồ code, 8. Kiểm thử và giới hạn xác nhận (+1 more)

### Community 66 - "README.md"
Cohesion: 0.17
Nodes (8): Dịch vụ AI Sinh trắc học IriAegis (`ai/`), Khởi chạy local (Python 3.10 + uv), Kiểm thử & Benchmark (A01), Thành phần & Model kế thừa, Design token trích xuất từ Android, Nguồn và phạm vi, Quy chuẩn Web tuần 2, Tài nguyên đã sử dụng trên Web

### Community 67 - "tunnel"
Cohesion: 0.20
Nodes (10): web, tunnel, command, cpus, depends_on, image, mem_limit, networks (+2 more)

### Community 68 - "IriAegis — Hệ thống điểm danh sinh trắc học khuôn mặt"
Cohesion: 0.20
Nodes (10): 1. Chạy trọn bộ bằng Docker Compose, 2. Chạy phát triển cục bộ (Web + Java + AI), Cấu trúc thư mục & tài liệu, IriAegis — Hệ thống điểm danh sinh trắc học khuôn mặt, Khởi chạy nhanh, Kiến trúc hệ thống, Lệnh kiểm thử, Phạm vi kiểm chứng & giới hạn còn lại (+2 more)

### Community 69 - "prepare-photo.js"
Cohesion: 0.44
Nodes (8): canvasToBlob(), computeScaledSize(), decodeImage(), detectMagicMime(), formatBytes(), isSupportedImageFile(), prepareFacePhoto(), QUALITIES

### Community 72 - "Đối chiếu chức năng Android và Web"
Cohesion: 0.22
Nodes (9): 1. Kết luận, 2. Bảng đối chiếu theo chức năng, 3. Liveness hiện tại, 4. Sai khác nghiệp vụ phải chốt, 5. Việc còn lại khi chuyển bản UI cục bộ sang vận hành thật, 6. Kiểm tra đã chạy trong lần rà soát, Bổ sung UI sau rà soát, Kiểm tra bổ sung ngày 17/11/2026 (+1 more)

### Community 73 - "healthcheck"
Cohesion: 0.50
Nodes (9): healthcheck, healthcheck, healthcheck, interval, retries, start_period, test, timeout (+1 more)

### Community 74 - "environment"
Cohesion: 0.22
Nodes (8): ports, environment, ports, IRIAEGIS_DEMO_PASSWORD, SPRING_PROFILES_ACTIVE, services, ai, backend

### Community 75 - "updates"
Cohesion: 0.25
Nodes (7): interval, updates, directory, open-pull-requests-limit, package-ecosystem, schedule, version

### Community 76 - "PasswordRecovery.java"
Cohesion: 0.14
Nodes (4): PasswordRecovery, RecoveryController, ForgotRequest, ResetRequest

### Community 77 - "Chương 3. Thống kê Sinh trắc học & Đánh giá Khoa học (NIST FRTE & ISO/IEC 30107-3)"
Cohesion: 0.40
Nodes (5): 3.1. Xác minh 1:1 (Verification) — Các chỉ số bắt buộc phải thuộc lòng, 3.2. Nhận diện 1:N (Kiosk) — Bẫy xác suất Union Bound mà 90% Dev bị dính, 3.3. Chống giả mạo (PAD — Chuẩn ISO/IEC 30107-3), 3.4. Lỗi chí mạng nhất khi đánh giá AI: Data Leakage theo người, Chương 3. Thống kê Sinh trắc học & Đánh giá Khoa học (NIST FRTE & ISO/IEC 30107-3)

### Community 78 - "ADR 0002: Hàng đợi tác vụ nền và điểm danh idempotent trên PostgreSQL"
Cohesion: 0.29
Nodes (6): ADR 0002: Hàng đợi tác vụ nền và điểm danh idempotent trên PostgreSQL, Bối cảnh, Chi phí và đánh đổi, Phương án cân nhắc, Quyết định, Điều kiện xem lại

### Community 79 - ".prettierrc.json"
Cohesion: 0.29
Nodes (6): arrowParens, printWidth, semi, singleQuote, tabWidth, trailingComma

### Community 80 - "IriAegis — Lộ trình phát triển cá nhân"
Cohesion: 0.29
Nodes (7): Backlog theo thứ tự, Bằng chứng cho CV, Bộ kế hoạch triển khai, IriAegis — Lộ trình phát triển cá nhân, Quy trình Agile cho một người, Sprint đầu — Web đọc dữ liệu từ backend Java, Stack đề xuất

### Community 82 - "ADR 0001: Kiến trúc Vertical Slice với Spring Boot 4 và JdbcClient"
Cohesion: 0.33
Nodes (5): ADR 0001: Kiến trúc Vertical Slice với Spring Boot 4 và JdbcClient, Bối cảnh, Chi phí và đánh đổi, Phương án cân nhắc, Điều kiện xem lại

### Community 84 - "Ponytail"
Cohesion: 0.40
Nodes (4): Before you write, Levels, Ponytail, The smallest complete change

### Community 85 - "numpy"
Cohesion: 0.09
Nodes (26): align_face_112(), extract_5pts_from_mediapipe(), BiometricError, cosine_similarity(), FaceBox, liveness_crop_bounds(), assess_face_quality(), estimate_head_pose() (+18 more)

### Community 86 - "Môi trường và đường phát hành"
Cohesion: 0.33
Nodes (5): Khi release lỗi, Kế hoạch kiểm thử, CI/CD và vận hành, Môi trường và đường phát hành, Pipeline theo sự kiện, Quan sát và quản trị dữ liệu

### Community 88 - "AbstractApiTest"
Cohesion: 0.16
Nodes (5): AbstractApiTest, AttendanceApiTest, EmailReportApiTest, SubjectApiTest, Checkpoint cho issue đang làm

### Community 89 - "BiometricError"
Cohesion: 0.11
Nodes (7): crop_for_scale(), MultiScaleOnnxPad, PadBox, _softmax(), sha256_file(), test_crop_for_scale_handles_27_and_40_safely(), test_multiscale_onnx_pad_returns_scale_breakdown()

### Community 90 - ".classSessionKiosk1ToNRotatingQrAndStudentPortalWorkEndToEnd"
Cohesion: 0.39
Nodes (4): AiClient, EmbedResult, VerifyProbe, ClassroomV2ApiTest

### Community 91 - "ADR 0003: Xác minh danh tính 1:1 gắn phiên điểm danh và baseline MobileFaceNet 192 chiều"
Cohesion: 0.50
Nodes (3): ADR 0003: Xác minh danh tính 1:1 gắn phiên điểm danh và baseline MobileFaceNet 192 chiều, Bối cảnh, Quyết định

### Community 92 - "Kiến trúc đích và nền code"
Cohesion: 0.50
Nodes (4): Biên module và dữ liệu, Hợp đồng và ranh giới tin cậy, Kiến trúc đích và nền code, Những quyết định cần chốt đúng lúc

### Community 93 - "Kế hoạch giao sản phẩm"
Cohesion: 0.50
Nodes (4): Backlog và thứ tự bàn giao, Kế hoạch giao sản phẩm, Quy trình solo từ yêu cầu tới nghiệm thu, Sprint đầu có thể giao ngay

### Community 106 - "extract_lfw.py"
Cohesion: 0.17
Nodes (11): download_all(), _download_with_resume(), main(), resolve_lfw_images_root(), sha256_file(), _l2_normalize(), main(), _download_file() (+3 more)

### Community 107 - "BiometricPipeline"
Cohesion: 0.18
Nodes (12): _benchmark_concurrency(), _load_real_face_bank(), _measure_stage_breakdown(), _stats(), _percentile(), run_benchmark(), _extract_aligned_192(), _extract_unaligned_192() (+4 more)

### Community 108 - "Khởi động một phiên trên bất kỳ nền tảng nào"
Cohesion: 0.12
Nodes (8): BiometricMathTest, LivenessChallengeServiceTest, QueryParamsTest, Khởi động một phiên trên bất kỳ nền tảng nào, Mẫu giao việc cho phiên mới, Điểm dừng AI-1 (2026-12-01 — 5-pt Umeyama + FQA + ArcFace 512-D ONNX + Platt Calibration), Điểm dừng AI-3 (2026-12-01 — Multi-Scale ONNX PAD + Bỏ PyTorch + Signed Flash-Order Challenge), Điểm dừng AI-4 (2026-12-01 — Siết AI-3 + `pgvector` HNSW + MediaPipe Pool + INT8 Quantization Study)

### Community 109 - "IriAegis Model Card"
Cohesion: 0.33
Nodes (5): 1. Face Embedding Encoder (Primary): `w600k_mbf.onnx`, 2. Face Embedding Encoder (Legacy Baseline & Rollback): `mobile_face_net.tflite`, 3. Passive Presentation Attack Detection (PAD): Multi-Scale ONNX Ensemble, 4. Face Landmark Detector: `public/models/face-landmarker/face_landmarker.task`, IriAegis Model Card

### Community 110 - "Quy tắc phát triển IriAegis"
Cohesion: 0.50
Nodes (4): Cách làm việc, Giao diện, Quy tắc phát triển IriAegis, Đọc code và kiểm thử theo phạm vi

### Community 111 - "liveness-support.test.js"
Cohesion: 0.21
Nodes (11): lockCamera(), sampleFaceCore(), requestLivenessChallenge(), cameraMeasurementContext(), copy(), downloadFlashSupport(), flashSupportReport(), history (+3 more)

### Community 116 - "PortalRouter.jsx"
Cohesion: 0.70
Nodes (4): readMode(), PortalRouter(), DemoPortal(), ServerPortal()

## Knowledge Gaps
- **1 isolated node(s):** `vn.iriaegis:iriaegis-backend`
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 610 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **25 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Khởi động một phiên trên bất kỳ nền tảng nào` connect `Khởi động một phiên trên bất kỳ nền tảng nào` to `AbstractApiTest`, `eval_pad.py`, `handoff.md`?**
  _High betweenness centrality (0.328) - this node is a cross-community bridge._
- **What connects `vn.iriaegis:iriaegis-backend` to the rest of the system?**
  _1 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `ClassroomV2ApiTest.java` be split into smaller, more focused modules?**
  _Cohesion score 0.14333333333333334 - nodes in this community are weakly interconnected._
- **Why does `Checkpoint cho issue đang làm` connect `AbstractApiTest` to `SecurityConfig.java`, `EmailRecipients`, `Khởi động một phiên trên bất kỳ nền tảng nào`, `.upload`, `org.junit.jupiter.api.Test`, `.invalid`?**
  _High betweenness centrality (0.219) - this node is a cross-community bridge._
- **Should `Account` be split into smaller, more focused modules?**
  _Cohesion score 0.07723855092276145 - nodes in this community are weakly interconnected._
- **Why does `FlashSampler` connect `liveness-flow.test.js` to `landmark-input.js`, `Khởi động một phiên trên bất kỳ nền tảng nào`, `liveness-support.test.js`?**
  _High betweenness centrality (0.218) - this node is a cross-community bridge._
- **Should `SecurityConfig.java` be split into smaller, more focused modules?**
  _Cohesion score 0.05889724310776942 - nodes in this community are weakly interconnected._