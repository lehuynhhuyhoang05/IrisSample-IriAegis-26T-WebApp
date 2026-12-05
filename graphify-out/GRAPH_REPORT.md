# Graph Report - iris-aegis-web  (2026-12-05)

## Corpus Check
- 298 files · ~176,012 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 27 file(s) not represented in the graph (top: .css 11, (none) 10, .csv 1)

## Summary
- 2272 nodes · 7049 edges · 119 communities (93 shown, 26 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 354 edges (avg confidence: 0.86)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `67e11a92`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Field
- ApiError.java
- DemoBackupPage.jsx
- Account
- SecurityConfig.java
- BiometricVerification
- quantize_arcface_int8.py
- Attendance.java
- Thiết kế IriAegis Web
- ReportEmailJobs
- org.springframework.security.oauth2.jwt.Jwt
- Sessions
- spring
- Notice
- integration
- icons.js
- Giáo trình Chuyên sâu AI Engineer & Computer Science cho Full-Stack Developer — Dự án IriAegis
- package.json
- numpy
- Module
- benchmark.py
- ref_node_assert
- demo-domain.js
- quality.yml
- server-fixture.js
- eval_pad.py
- Button
- README.md
- StudentPortalService
- uuid
- .invalid
- Liveness nhóm 4 — Chuyển toàn bộ luồng kiểm tra sang Web
- use-photo-camera.js
- org.springframework.jdbc.core.simple.JdbcClient
- 2. Chi tiết Kế hoạch Triển khai 4 Chặng (Đã hiệu chỉnh thực tế)
- use-liveness-camera.js
- PasswordRecovery.java
- org.springframework.web.bind.annotation.PostMapping
- openapi-contract.mjs
- Systems & ML Scaling Benchmark Report (Chặng AI-4)
- liveness-flow.test.js
- IriAegis Web — Quy chuẩn giao diện và hướng dẫn cho thành viên
- org.springframework.web.bind.annotation.RestController
- main.py
- compose.yaml
- main.jsx
- @playwright/test
- liveness.spec.js
- ClassSessions
- compose-smoke
- db
- ai-tests.yml
- ServerSessionProvider
- getCoverCrop
- org.junit.jupiter.api.Test
- RootAdminBootstrap.java
- ApiError
- ai
- backend
- scripts
- options
- web
- environment
- Phần hợp đồng đã nối
- LivenessChallengeService
- README.md
- tunnel
- IriAegis — Hệ thống điểm danh sinh trắc học khuôn mặt
- prepare-photo.js
- LivenessStateMachine
- MutableClock
- benchmark_pgvector.py
- healthcheck
- environment
- updates
- Accounts
- Đối chiếu Web với API nhóm 1
- ADR 0002: Hàng đợi tác vụ nền và điểm danh idempotent trên PostgreSQL
- .prettierrc.json
- IriAegis — Lộ trình phát triển cá nhân
- IriAegisApplication.java
- ADR 0001: Kiến trúc Vertical Slice với Spring Boot 4 và JdbcClient
- Liveness Web: phản xạ ánh sáng từ chối người thật trên iPhone
- Ponytail
- numpy
- Môi trường và đường phát hành
- Nhóm 5 → Nhóm 1: Chốt thông tin tích hợp API thật
- AbstractApiTest
- BiometricError
- .classSessionKiosk1ToNRotatingQrAndStudentPortalWorkEndToEnd
- ADR 0003: Xác minh danh tính 1:1 gắn phiên điểm danh và baseline MobileFaceNet 192 chiều
- Kiến trúc đích và nền code
- Kế hoạch giao sản phẩm
- AiClient
- backup-db.sh script
- restore-db.sh script
- vn.iriaegis:iriaegis-backend
- Đối chiếu chức năng Android và Web
- extract_lfw.py
- BiometricPipeline
- Khởi động một phiên trên bất kỳ nền tảng nào
- IriAegis Model Card
- Rà soát UX và bản Web kết nối server
- useLivenessCamera
- AppRouter.jsx
- HealthController.java
- Chương 5. ML Systems, Concurrency & Tối ưu Suy luận (ONNX Runtime + Quantization)
- StudentAuth
- Bản đồ source frontend
- face-landmarker/README.md

## God Nodes (most connected - your core abstractions)
1. `ApiError` - 102 edges
2. `Button()` - 92 edges
3. `Account` - 75 edges
4. `Field()` - 66 edges
5. `useTask()` - 54 edges
6. `Sessions` - 52 edges
7. `Dialog()` - 50 edges
8. `react` - 50 edges
9. `PageHeader()` - 48 edges
10. `BiometricVerification` - 42 edges

## Surprising Connections (you probably didn't know these)
- `Phần đã chuyển sang Web` --references--> `isFaceInsideGuide()`  [INFERRED]
  docs/engineering/LIVENESS.md → frontend/src/liveness/face-guide.js
- `Những gì xác nhận được` --references--> `evaluateFlash()`  [INFERRED]
  docs/archive/ios-liveness-report.md → frontend/src/liveness/flash-challenge.js
- `Điểm dừng AI-3 (2026-12-01 — Multi-Scale ONNX PAD + Bỏ PyTorch + Signed Flash-Order Challenge)` --references--> `FlashSampler`  [INFERRED]
  docs/engineering/handoff.md → frontend/src/liveness/flash-challenge.js
- `Đặt tên và chọn vị trí` --references--> `useServerResource()`  [INFERRED]
  docs/engineering/SOURCE-MAP.md → frontend/src/server/api/use-server-resource.js
- `1. Phạm vi & Thiết kế Thực nghiệm (Tuân thủ `iriaegis-ai-evaluation`)` --references--> `split_subject_disjoint()`  [INFERRED]
  docs/engineering/eval-report.md → ai/eval/dataset.py

## Import Cycles
- None detected.

## Communities (119 total, 26 thin omitted)

### Community 0 - "Field"
Cohesion: 0.11
Nodes (66): changeMode(), queryString(), unwrap(), API_PROFILE, attendanceBody(), changePasswordBody(), entityBody(), legacySource (+58 more)

### Community 2 - "DemoBackupPage.jsx"
Cohesion: 0.14
Nodes (21): prepare(), exportAttachment(), exportRows(), reportCSV(), decode(), decryptBackup(), encode(), encryptBackup() (+13 more)

### Community 3 - "Account"
Cohesion: 0.09
Nodes (10): Account, EmailRecipients, Input, ListResponse, Recipient, StudentPhotos, Students, Input (+2 more)

### Community 4 - "SecurityConfig.java"
Cohesion: 0.09
Nodes (3): PasswordConfig, SecurityConfig, RequestIdFilter

### Community 5 - "BiometricVerification"
Cohesion: 0.14
Nodes (13): BiometricMath, ModelProfile, BiometricVerification, ClaimedSession, EnrollmentResult, HnswCandidate, IdentifiedCheckin, MatchCandidate (+5 more)

### Community 6 - "quantize_arcface_int8.py"
Cohesion: 0.18
Nodes (6): _AlignedFaceReader, _eval_pairs(), main(), _new_cpu_session(), _preprocess_aligned_bgr(), _run_embeddings_and_latency()

### Community 8 - "Thiết kế IriAegis Web"
Cohesion: 0.20
Nodes (9): Bố cục điều hướng, Chuyển động tương tác, Kiểm tra, Màn điểm danh và form, Nguồn quy chuẩn, Nội dung và trạng thái, Thiết kế IriAegis Web, Trình bày camera cho người dùng (+1 more)

### Community 9 - "ReportEmailJobs"
Cohesion: 0.20
Nodes (8): StudentTotal, Summary, ReportEmailJobs, Accepted, Pending, Result, TypeReference<>, ReportEmailCsvTest

### Community 10 - "org.springframework.security.oauth2.jwt.Jwt"
Cohesion: 0.11
Nodes (9): AttendanceController, AdminController, SubjectController, EmailReportController, SendReportRequest, StudentController, EnrollmentRequest, ResetPasswordRequest (+1 more)

### Community 11 - "Sessions"
Cohesion: 0.09
Nodes (11): ClassSessionController, OpenRequest, AuthController, LoginRequest, PasswordRequest, RefreshRequest, Sessions, LoginTokens (+3 more)

### Community 12 - "spring"
Cohesion: 0.05
Nodes (37): base-url, jwt-key, reset-from, require-liveness-challenge, timeout-ms, password, url, username (+29 more)

### Community 13 - "Notice"
Cohesion: 0.17
Nodes (25): CameraCapture(), appendLivenessChallenge(), today(), ClassroomSessionPanel(), refresh(), hasStoredSessionFlag(), KioskDialog(), handleCapture() (+17 more)

### Community 14 - "integration"
Cohesion: 0.06
Nodes (34): DATABASE_PASSWORD, IRIAEGIS_DEMO_PASSWORD, POSTGRES_DB, POSTGRES_PASSWORD, POSTGRES_USER, env, runs-on, services (+26 more)

### Community 15 - "icons.js"
Cohesion: 0.06
Nodes (63): PhotoCamera(), FullLivenessCamera(), ComponentsExample(), Example(), colors, Foundation(), Guide(), items (+55 more)

### Community 16 - "Giáo trình Chuyên sâu AI Engineer & Computer Science cho Full-Stack Developer — Dự án IriAegis"
Cohesion: 0.08
Nodes (25): 1.1. Tại sao cắt bounding box (`ai/pipeline.py` hiện tại) phá hỏng độ chính xác?, 1.2. Toán học của 5-Point Similarity Transform (Thuật toán Umeyama 1991), 1.3. Face Quality Assessment (FQA) — Cổng lọc đầu vào trước khi chạy AI, 2.1. Từ Classification truyền thống đến Open-Set Metric Learning, 2.2. ArcFace Loss (Deng et al., CVPR 2019) hoạt động như thế nào?, 2.3. Giải phẫu vụ "Mặt bạn vs Donald Trump = 69%" và lỗi nghiệp vụ ẩn sau nó, 2.4. Score Calibration — Biến Cosine thành Xác suất có ý nghĩa thật, 3.1. Xác minh 1:1 (Verification) — Các chỉ số bắt buộc phải thuộc lòng (+17 more)

### Community 17 - "package.json"
Cohesion: 0.09
Nodes (28): devDependencies, ajv@^8.20.0, ajv-formats@^3.0.1, eslint@^10.14.0, @eslint/js@^10.0.1, globals@^17.14.0, @playwright/test@^1.65.0, prettier@^3.10.1 (+20 more)

### Community 18 - "numpy"
Cohesion: 0.15
Nodes (25): main(), _plot_platt_reliability(), _plot_roc_and_det(), _plot_score_distributions(), run_verification_benchmark(), _score_pairs(), _ten_fold_cv_accuracy(), apply_platt() (+17 more)

### Community 19 - "Module"
Cohesion: 0.05
Nodes (35): Conv_block, Depth_Wise, Depth_Wise_SE, Flatten, L2Norm, Linear_block, MiniFASNet, MiniFASNetSE (+27 more)

### Community 20 - "benchmark.py"
Cohesion: 0.11
Nodes (15): _benchmark_concurrency(), _load_real_face_bank(), main(), _stats(), _percentile(), plot_systems_chart(), _process_rss_mb(), run_benchmark() (+7 more)

### Community 21 - "ref_node_assert"
Cohesion: 0.29
Nodes (7): ApiError, createApiClient(), refresh(), request(), send(), listResult(), readAllPages()

### Community 22 - "demo-domain.js"
Cohesion: 0.15
Nodes (32): Filters(), useCourseFilter(), DemoAttendancePage(), credentials(), classifyAttendance(), command(), dateLabel(), email() (+24 more)

### Community 23 - "quality.yml"
Cohesion: 0.08
Nodes (23): concurrency, cancel-in-progress, group, jobs, quality, name, on, merge_group (+15 more)

### Community 24 - "server-fixture.js"
Cohesion: 0.21
Nodes (10): dereference(), matchOperation(), requestErrors(), responseErrors(), validate(), attendance(), actor, fixture() (+2 more)

### Community 25 - "eval_pad.py"
Cohesion: 0.09
Nodes (23): build_verification_pairs(), _lfw_image_path(), load_lfw_official_pairs(), load_manifest(), PairRecord, SampleRecord, split_subject_disjoint(), _build_threshold_sweep() (+15 more)

### Community 26 - "Button"
Cohesion: 0.15
Nodes (48): save(), DemoCheckinTool(), perform(), DemoHomePage(), DemoAuthPage(), submit(), CourseDetail(), defaultRow() (+40 more)

### Community 27 - "README.md"
Cohesion: 0.12
Nodes (11): Cách làm việc, Giao diện, Quy tắc phát triển IriAegis, Đọc code và kiểm thử theo phạm vi, 1. Hiện trạng Baseline vs Kiến trúc Đích, 3. Ánh xạ Thành quả → CV / Portfolio (Chỉ điền số đo thật sau mỗi chặng), Kế hoạch Kỹ thuật Chi tiết — Nâng cấp AI Engineering & Computer Science (IriAegis), Những hạn chế đã đo được ở Baseline hiện tại (`feat/java-foundation` @ `f97d093`) (+3 more)

### Community 28 - "StudentPortalService"
Cohesion: 0.47
Nodes (4): StudentPortalService, AttendanceItem, CourseProgress, Dashboard

### Community 31 - "Liveness nhóm 4 — Chuyển toàn bộ luồng kiểm tra sang Web"
Cohesion: 0.11
Nodes (19): 1. Bản đang dùng, 2. Luồng sử dụng, 3. Đối chiếu source Android → Web, 4. API MiniVision giữ nguyên, 5. Chạy và test bằng tay, 6. Kiểm thử và giới hạn thực tế, 7. Cập nhật nguồn nhóm 4 ngày 17/11/2026, Bản sửa báo nhầm “Chuyển động nhảy khung” (+11 more)

### Community 32 - "use-photo-camera.js"
Cohesion: 0.17
Nodes (13): cameraError(), usePhotoCamera(), checkPhoto(), LIVENESS_BASE_URL, predictLiveness(), requestLivenessChallenge(), validateLivenessResult(), getLivenessCrop() (+5 more)

### Community 33 - "org.springframework.jdbc.core.simple.JdbcClient"
Cohesion: 0.11
Nodes (8): Subjects, StudentCsvJobs, Pending, Result, JobSource, JobView, SubjectInputTest, Quyết định

### Community 34 - "2. Chi tiết Kế hoạch Triển khai 4 Chặng (Đã hiệu chỉnh thực tế)"
Cohesion: 0.25
Nodes (8): 2. Chi tiết Kế hoạch Triển khai 4 Chặng (Đã hiệu chỉnh thực tế), CHẶNG AI-1 — Độ chính xác Cốt lõi & Ablation Thực nghiệm (`69%` Impostor Overlap), CHẶNG AI-2 — Bộ Đánh giá Sinh trắc học 2 Track (`ai/eval/`) — Số liệu Thật cho CV, CHẶNG AI-3 — Multi-scale ONNX PAD + Signed Flash-Order Challenge Nonce, CHẶNG AI-4 — Computer Science & ML Systems (`pgvector` HNSW + Concurrency + INT8 Quantization), Danh sách hạng mục kỹ thuật, Hợp đồng SQL Migration `V14__upgrade_embeddings_to_512d.sql`, Tiêu chí nghiệm thu Chặng AI-1

### Community 35 - "use-liveness-camera.js"
Cohesion: 0.20
Nodes (11): detectionRegion(), detectVisibleFaces(), normalizeDetections(), overlap(), clamp(), eyeAspectRatio(), EyeCalibration, LANDMARK_MODEL (+3 more)

### Community 37 - "org.springframework.web.bind.annotation.PostMapping"
Cohesion: 0.13
Nodes (5): Bucket, RecoveryController, ForgotRequest, ResetRequest, Accepted

### Community 38 - "openapi-contract.mjs"
Cohesion: 0.24
Nodes (8): audit(), coverage, ajv, document, duplicates, operations, spec, validators

### Community 39 - "Systems & ML Scaling Benchmark Report (Chặng AI-4)"
Cohesion: 0.33
Nodes (6): 1. Vector Search Scaling: `pgvector` `0.8.7` HNSW vs Exact Scan vs NumPy, 2. INT8 Static Quantization (QDQ) trên LFW 6.000 cặp & Bất ngờ Phần cứng CPU, 3. Song song hóa MediaPipe `FaceLandmarker` Pool (`queue.Queue`) & Load Benchmark, Kết luận kỹ thuật (Tại sao vẫn giữ FP32 mặc định trên x86 CPU), Phân tích trung thực về Recall@10 trên tập tổng hợp 100K, Systems & ML Scaling Benchmark Report (Chặng AI-4)

### Community 40 - "liveness-flow.test.js"
Cohesion: 0.18
Nodes (8): 9. Lượt iPhone đạt trong file hỗ trợ số 3, checkFlashMetrics(), evaluateFlash(), FLASH_LIMITS, FLASH_PROFILE, FLASH_TIMING, FlashSampler, samples

### Community 41 - "IriAegis Web — Quy chuẩn giao diện và hướng dẫn cho thành viên"
Cohesion: 0.12
Nodes (17): 1. Mở bộ mẫu, 2. Quyết định thiết kế, 3. Cấu trúc source giao diện, 4. Token dùng chung, 5. Cách dùng component, 6. Camera và trạng thái nghiệp vụ, 7. Responsive, bàn phím và nội dung, 8. Checklist tự kiểm tra trước PR (+9 more)

### Community 43 - "main.py"
Cohesion: 0.22
Nodes (6): embed_face(), handle_biometric_error(), health(), predict_liveness(), verify_liveness_and_embed(), decode_image_bgr()

### Community 44 - "compose.yaml"
Cohesion: 0.12
Nodes (15): driver, driver, name, networks, app, data, services, volumes (+7 more)

### Community 45 - "main.jsx"
Cohesion: 0.14
Nodes (10): dependencies, @fontsource/be-vietnam-pro@^5.3.0, @phosphor-icons/react@^2.1.10, qrcode@^1.5.4, react@^19.0.0, react-dom@^19.0.0, @fontsource/be-vietnam-pro, @phosphor-icons/react (+2 more)

### Community 47 - "liveness.spec.js"
Cohesion: 0.30
Nodes (6): completeActive(), fullCameraFixture(), startFull(), fake, real, real

### Community 48 - "ClassSessions"
Cohesion: 0.17
Nodes (7): ClassSessions, PublicSession, RecentCheckin, SessionRecord, SessionView, QrTotp, QrTotpTest

### Community 49 - "compose-smoke"
Cohesion: 0.08
Nodes (25): env, name, runs-on, steps, timeout-minutes, concurrency, cancel-in-progress, group (+17 more)

### Community 50 - "db"
Cohesion: 0.14
Nodes (14): cpus, environment, image, init, mem_limit, networks, ports, restart (+6 more)

### Community 51 - "ai-tests.yml"
Cohesion: 0.08
Nodes (24): concurrency, cancel-in-progress, group, jobs, pytest, name, on, pull_request (+16 more)

### Community 52 - "ServerSessionProvider"
Cohesion: 0.19
Nodes (15): readMode(), PortalRouter(), DemoPortal(), normalizeBaseURL(), DEFAULT_API_URL, readBaseURL(), loginBody(), readTokens() (+7 more)

### Community 53 - "getCoverCrop"
Cohesion: 0.44
Nodes (4): getCoverCrop(), faceGuide(), isFaceInsideGuide(), FaceGuide()

### Community 54 - "org.junit.jupiter.api.Test"
Cohesion: 0.26
Nodes (3): AuthApiTest, StudentCsvAndPayloadTest, EnrollmentApiTest

### Community 56 - "ApiError"
Cohesion: 0.28
Nodes (5): Attendance, Input, Receipt, WriteResult, ApiError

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

### Community 65 - "LivenessChallengeService"
Cohesion: 0.24
Nodes (6): BiometricAttendanceController, StartSessionRequest, LivenessChallengeController, LivenessChallengeService, IssuedChallenge, StoredChallenge

### Community 66 - "README.md"
Cohesion: 0.19
Nodes (8): Dịch vụ AI Sinh trắc học IriAegis (`ai/`), Khởi chạy local (Python 3.10 + uv), Kiểm thử & Benchmark (A01), Thành phần & Model kế thừa, Design token trích xuất từ Android, Nguồn và phạm vi, Quy chuẩn Web tuần 2, Tài nguyên đã sử dụng trên Web

### Community 67 - "tunnel"
Cohesion: 0.20
Nodes (10): web, tunnel, command, cpus, depends_on, image, mem_limit, networks (+2 more)

### Community 68 - "IriAegis — Hệ thống điểm danh sinh trắc học khuôn mặt"
Cohesion: 0.17
Nodes (12): 1. Chạy trọn bộ bằng Docker Compose, 1. Độ chính xác sinh trắc học — Track A trên LFW (`6.000` cặp 1:1 & `N=500` Open-Set 1:N), 2. Chạy phát triển cục bộ (Web + Java + AI), 2. Tối ưu hệ thống — `pgvector` HNSW, `FaceLandmarker` Pool, ONNX PAD & INT8 Study, Cấu trúc thư mục & tài liệu, IriAegis — Hệ thống điểm danh sinh trắc học khuôn mặt, Khởi chạy nhanh, Kiến trúc hệ thống (+4 more)

### Community 69 - "prepare-photo.js"
Cohesion: 0.44
Nodes (8): canvasToBlob(), computeScaledSize(), decodeImage(), detectMagicMime(), formatBytes(), isSupportedImageFile(), prepareFacePhoto(), QUALITIES

### Community 72 - "benchmark_pgvector.py"
Cohesion: 0.29
Nodes (8): benchmark_scale(), _connect(), _format_pgvector(), _generate_clustered_vectors(), _latency_summary(), _load_db_password(), main(), _recall_at_k()

### Community 73 - "healthcheck"
Cohesion: 0.50
Nodes (9): healthcheck, healthcheck, healthcheck, interval, retries, start_period, test, timeout (+1 more)

### Community 74 - "environment"
Cohesion: 0.22
Nodes (8): ports, environment, ports, IRIAEGIS_DEMO_PASSWORD, SPRING_PROFILES_ACTIVE, services, ai, backend

### Community 75 - "updates"
Cohesion: 0.25
Nodes (7): interval, updates, directory, open-pull-requests-limit, package-ecosystem, schedule, version

### Community 76 - "Accounts"
Cohesion: 0.14
Nodes (5): Accounts, Credential, Registration, PasswordChange, PasswordRecovery

### Community 77 - "Đối chiếu Web với API nhóm 1"
Cohesion: 0.15
Nodes (12): 1. Kết quả, 2. Các phần thiếu / chưa khớp đã sửa, 3. Ma trận toàn bộ operation Web, 4. Có chức năng nào thừa không?, 5.1. Hai path bị khai báo trùng, 5.2. YAML và source backend cũ, 5.3. Các phần chưa có API, 5. Phần nhóm 1 cần chốt (+4 more)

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

### Community 83 - "Liveness Web: phản xạ ánh sáng từ chối người thật trên iPhone"
Cohesion: 0.15
Nodes (12): 10. Lỗi kết nối Cloudflare sau bước chụp — 17/11/2026, 1. Hiện tượng và số đo, 2. Điều kiện đã biết và phần còn thiếu, 3. Giả thuyết cần kiểm tra, 4. Dữ liệu có thể thu ngay từ Web, 5. Hướng phối hợp nhóm 4, 6. Trạng thái thay đổi frontend, 7. Thu số đo khi giao diện không bật debug — 16/11/2026 (+4 more)

### Community 84 - "Ponytail"
Cohesion: 0.40
Nodes (4): Before you write, Levels, Ponytail, The smallest complete change

### Community 85 - "numpy"
Cohesion: 0.08
Nodes (24): BiometricError, cosine_similarity(), FaceBox, liveness_crop_bounds(), assess_face_quality(), estimate_head_pose(), measure_blur_and_brightness(), _Lm (+16 more)

### Community 86 - "Môi trường và đường phát hành"
Cohesion: 0.40
Nodes (5): Khi release lỗi, Kế hoạch kiểm thử, CI/CD và vận hành, Môi trường và đường phát hành, Pipeline theo sự kiện, Quan sát và quản trị dữ liệu

### Community 87 - "Nhóm 5 → Nhóm 1: Chốt thông tin tích hợp API thật"
Cohesion: 0.17
Nodes (11): 1. Mục tiêu và tình trạng hiện tại, 2. Những thông tin cần bàn giao để bắt đầu kết nối, 3.1. Loại bỏ hai khai báo path trùng, 3.2. Giữ nhất quán với hợp đồng Web hiện có, 3. Các điểm cần thống nhất trong OpenAPI, 4. Các quy tắc nghiệp vụ cần xác nhận khi chạy thật, 5. Camera, ảnh và liveness: phần cần phối hợp thêm, 6. Những chức năng Android chưa có hợp đồng Web tương ứng (+3 more)

### Community 88 - "AbstractApiTest"
Cohesion: 0.18
Nodes (5): AbstractApiTest, AttendanceApiTest, EmailReportApiTest, SubjectApiTest, Checkpoint cho issue đang làm

### Community 89 - "BiometricError"
Cohesion: 0.20
Nodes (6): crop_for_scale(), MultiScaleOnnxPad, PadBox, _softmax(), test_crop_for_scale_handles_27_and_40_safely(), test_multiscale_onnx_pad_returns_scale_breakdown()

### Community 91 - "ADR 0003: Xác minh danh tính 1:1 gắn phiên điểm danh và baseline MobileFaceNet 192 chiều"
Cohesion: 0.50
Nodes (3): ADR 0003: Xác minh danh tính 1:1 gắn phiên điểm danh và baseline MobileFaceNet 192 chiều, Bối cảnh, Quyết định

### Community 92 - "Kiến trúc đích và nền code"
Cohesion: 0.50
Nodes (4): Biên module và dữ liệu, Hợp đồng và ranh giới tin cậy, Kiến trúc đích và nền code, Những quyết định cần chốt đúng lúc

### Community 93 - "Kế hoạch giao sản phẩm"
Cohesion: 0.50
Nodes (4): Backlog và thứ tự bàn giao, Kế hoạch giao sản phẩm, Quy trình solo từ yêu cầu tới nghiệm thu, Sprint đầu có thể giao ngay

### Community 94 - "AiClient"
Cohesion: 0.20
Nodes (5): AiClient, EmbedResult, VerifyProbe, HttpAiClient, BiometricApiTest

### Community 105 - "Đối chiếu chức năng Android và Web"
Cohesion: 0.20
Nodes (9): 1. Kết luận, 2. Bảng đối chiếu theo chức năng, 3. Liveness hiện tại, 4. Sai khác nghiệp vụ phải chốt, 5. Việc còn lại khi chuyển bản UI cục bộ sang vận hành thật, 6. Kiểm tra đã chạy trong lần rà soát, Bổ sung UI sau rà soát, Kiểm tra bổ sung ngày 17/11/2026 (+1 more)

### Community 106 - "extract_lfw.py"
Cohesion: 0.19
Nodes (10): download_all(), _download_with_resume(), main(), resolve_lfw_images_root(), sha256_file(), sha256_file(), _download_file(), ensure_arcface_model() (+2 more)

### Community 107 - "BiometricPipeline"
Cohesion: 0.18
Nodes (12): align_face_112(), extract_5pts_from_mediapipe(), _measure_stage_breakdown(), _extract_aligned_192(), _extract_unaligned_192(), run_ablation(), extract_lfw(), _gather_target_images() (+4 more)

### Community 108 - "Khởi động một phiên trên bất kỳ nền tảng nào"
Cohesion: 0.22
Nodes (7): BiometricMathTest, LivenessChallengeServiceTest, Khởi động một phiên trên bất kỳ nền tảng nào, Mẫu giao việc cho phiên mới, Điểm dừng AI-1 (2026-12-01 — 5-pt Umeyama + FQA + ArcFace 512-D ONNX + Platt Calibration), Điểm dừng AI-3 (2026-12-01 — Multi-Scale ONNX PAD + Bỏ PyTorch + Signed Flash-Order Challenge), Điểm dừng AI-4 (2026-12-01 — Siết AI-3 + `pgvector` HNSW + MediaPipe Pool + INT8 Quantization Study)

### Community 109 - "IriAegis Model Card"
Cohesion: 0.33
Nodes (5): 1. Face Embedding Encoder (Primary): `w600k_mbf.onnx`, 2. Face Embedding Encoder (Legacy Baseline & Rollback): `mobile_face_net.tflite`, 3. Passive Presentation Attack Detection (PAD): Multi-Scale ONNX Ensemble, 4. Face Landmark Detector: `public/models/face-landmarker/face_landmarker.task`, IriAegis Model Card

### Community 110 - "Rà soát UX và bản Web kết nối server"
Cohesion: 0.20
Nodes (9): 1. Kết luận về trải nghiệm trước khi sửa, 2. Rà soát theo nhóm tác vụ, 3. Hai chế độ dữ liệu, 4. Các API đã có phía frontend, 5. Chạy và thay địa chỉ server, 6. Các điểm nhóm 1 cần chuẩn hóa, 7. Bản đồ code, 8. Kiểm thử và giới hạn xác nhận (+1 more)

### Community 111 - "useLivenessCamera"
Cohesion: 0.19
Nodes (12): lockCamera(), sampleFaceCore(), cameraMeasurementContext(), copy(), downloadFlashSupport(), flashSupportReport(), history, rememberFlashCheck() (+4 more)

### Community 112 - "AppRouter.jsx"
Cohesion: 0.27
Nodes (4): AppRouter(), PortalRouter, PublicCheckinPage, StudentPortal

### Community 114 - "Chương 5. ML Systems, Concurrency & Tối ưu Suy luận (ONNX Runtime + Quantization)"
Cohesion: 0.40
Nodes (5): 5.1. Hai nút cổ chai hệ thống trong `ai/pipeline.py` hiện tại, 5.2. Thống nhất sang ONNX Runtime (ORT) & Threading, 5.3. Toán học của Quantization (FP32 → INT8), 5.4. Tại sao `ai/benchmark.py` hiện tại chưa đạt chuẩn & Cách đo đúng, Chương 5. ML Systems, Concurrency & Tối ưu Suy luận (ONNX Runtime + Quantization)

### Community 115 - "StudentAuth"
Cohesion: 0.14
Nodes (8): PublicCheckinController, StudentAuth, CredentialRow, StudentLoginResult, StudentProfile, StudentPortalController, LoginRequest, PasswordChangeRequest

### Community 116 - "Bản đồ source frontend"
Cohesion: 0.67
Nodes (3): Bản đồ source frontend, Nối backend Java, Đặt tên và chọn vị trí

## Knowledge Gaps
- **1 isolated node(s):** `vn.iriaegis:iriaegis-backend`
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 629 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **26 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Khởi động một phiên trên bất kỳ nền tảng nào` connect `Khởi động một phiên trên bất kỳ nền tảng nào` to `AbstractApiTest`, `eval_pad.py`, `README.md`?**
  _High betweenness centrality (0.220) - this node is a cross-community bridge._
- **What connects `vn.iriaegis:iriaegis-backend` to the rest of the system?**
  _1 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Field` be split into smaller, more focused modules?**
  _Cohesion score 0.10975085910652921 - nodes in this community are weakly interconnected._
- **Why does `FlashSampler` connect `liveness-flow.test.js` to `use-photo-camera.js`, `use-liveness-camera.js`, `Khởi động một phiên trên bất kỳ nền tảng nào`, `useLivenessCamera`?**
  _High betweenness centrality (0.217) - this node is a cross-community bridge._
- **Should `ApiError.java` be split into smaller, more focused modules?**
  _Cohesion score 0.06901960784313725 - nodes in this community are weakly interconnected._
- **Why does `Điểm dừng AI-3 (2026-12-01 — Multi-Scale ONNX PAD + Bỏ PyTorch + Signed Flash-Order Challenge)` connect `Khởi động một phiên trên bất kỳ nền tảng nào` to `liveness-flow.test.js`?**
  _High betweenness centrality (0.217) - this node is a cross-community bridge._
- **Should `DemoBackupPage.jsx` be split into smaller, more focused modules?**
  _Cohesion score 0.14285714285714285 - nodes in this community are weakly interconnected._