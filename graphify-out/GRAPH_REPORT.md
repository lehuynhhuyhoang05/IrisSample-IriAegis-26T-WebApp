# Graph Report - iris-aegis-web  (2026-11-28)

## Corpus Check
- 255 files · ~145,309 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 25 file(s) not represented in the graph (top: .css 11, (none) 10, .properties 1)

## Summary
- 1924 nodes · 6002 edges · 104 communities (85 shown, 19 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 292 edges (avg confidence: 0.86)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `f97d0931`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- useTask
- org.junit.jupiter.api.Test
- icons.js
- Account
- SecurityConfig.java
- BiometricVerification
- org.springframework.security.oauth2.jwt.Jwt
- ApiError.java
- ReportEmailJobs.java
- demo-domain.js
- org.springframework.web.bind.annotation.GetMapping
- Sessions
- spring
- Button
- integration
- BiometricApiTest.java
- Sổ tay Kiến thức AI Engineer & Computer Science — Dự án IriAegis
- package.json
- StudentAuth
- Module
- DemoReportsPage.jsx
- StudentPortal.jsx
- pipeline.py
- quality.yml
- @playwright/test
- ReportEmailJobs
- README.md
- handoff.md
- org.springframework.jdbc.core.simple.JdbcClient
- org.springframework.web.multipart.MultipartFile
- tools.jackson.databind.JsonNode
- Liveness nhóm 4 — Chuyển toàn bộ luồng kiểm tra sang Web
- use-liveness-camera.js
- test_pipeline.py
- AppRouter.jsx
- landmark-input.js
- Dialog
- BiometricError
- ApiError
- Accounts
- liveness-flow.test.js
- IriAegis Web — Quy chuẩn giao diện và hướng dẫn cho thành viên
- useLivenessCamera
- benchmark.py
- compose.yaml
- main.jsx
- Lộ trình 4 Chặng phát triển AI & CS
- DemoControls.jsx
- compose-smoke
- db
- StudentPortalController
- Liveness Web: phản xạ ánh sáng từ chối người thật trên iPhone
- FullLivenessCamera.jsx
- EmailRecipients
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
- DemoBackupPage.jsx
- LivenessStateMachine
- MutableClock
- Đối chiếu chức năng Android và Web
- healthcheck
- environment
- updates
- StudentCsv.java
- StudentPortalService
- ADR 0002: Hàng đợi tác vụ nền và điểm danh idempotent trên PostgreSQL
- .prettierrc.json
- IriAegis — Lộ trình phát triển cá nhân
- IriAegisApplication.java
- ADR 0001: Kiến trúc Vertical Slice với Spring Boot 4 và JdbcClient
- isFaceInsideGuide
- Ponytail
- Quy tắc phát triển IriAegis
- Môi trường và đường phát hành
- PortalRouter.jsx
- ClassSessionController
- AdminController
- ADR 0003: Xác minh danh tính 1:1 gắn phiên điểm danh và baseline MobileFaceNet 192 chiều
- Kiến trúc đích và nền code
- Kế hoạch giao sản phẩm
- Bàn giao giữa người phát triển và coding agent
- backup-db.sh script
- restore-db.sh script
- vn.iriaegis:iriaegis-backend

## God Nodes (most connected - your core abstractions)
1. `ApiError` - 99 edges
2. `Button()` - 93 edges
3. `Account` - 75 edges
4. `Field()` - 66 edges
5. `useTask()` - 54 edges
6. `Sessions` - 52 edges
7. `Dialog()` - 50 edges
8. `react` - 50 edges
9. `PageHeader()` - 48 edges
10. `BiometricVerification` - 39 edges

## Surprising Connections (you probably didn't know these)
- `Đặt tên và chọn vị trí` --references--> `useServerResource()`  [INFERRED]
  docs/engineering/SOURCE-MAP.md → src/server/api/use-server-resource.js
- `Những gì xác nhận được` --references--> `evaluateFlash()`  [INFERRED]
  docs/archive/BAO-CAO-LIVENESS-IOS.md → src/liveness/flash-challenge.js
- `Phần đã chuyển sang Web` --references--> `isFaceInsideGuide()`  [INFERRED]
  docs/engineering/LIVENESS.md → src/liveness/face-guide.js
- `Checkpoint cho issue đang làm` --references--> `SubjectInput`  [INFERRED]
  docs/engineering/handoff.md → backend/src/main/java/vn/iriaegis/catalog/SubjectInput.java
- `Checkpoint cho issue đang làm` --references--> `RequestIdFilter`  [INFERRED]
  docs/engineering/handoff.md → backend/src/main/java/vn/iriaegis/web/RequestIdFilter.java

## Import Cycles
- None detected.

## Communities (104 total, 19 thin omitted)

### Community 0 - "useTask"
Cohesion: 0.06
Nodes (98): react, changeMode(), CameraCapture(), ApiError, createApiClient(), refresh(), request(), send() (+90 more)

### Community 1 - "org.junit.jupiter.api.Test"
Cohesion: 0.08
Nodes (14): AiClient, EmbedResult, VerifyProbe, HttpAiClient, AbstractApiTest, AttendanceApiTest, AuthApiTest, BiometricApiTest (+6 more)

### Community 2 - "icons.js"
Cohesion: 0.08
Nodes (47): DemoBiometricsPage(), IrisUnavailable(), QrProjectorDialog(), ComponentsExample(), Example(), colors, Foundation(), Guide() (+39 more)

### Community 3 - "Account"
Cohesion: 0.10
Nodes (7): Summary, Account, Students, Input, Membership, Student, QueryParamsTest

### Community 4 - "SecurityConfig.java"
Cohesion: 0.06
Nodes (4): PasswordConfig, SecurityConfig, CsvPayload, RequestIdFilter

### Community 5 - "BiometricVerification"
Cohesion: 0.09
Nodes (15): ClassSessions, PublicSession, RecentCheckin, SessionRecord, SessionView, QrTotp, BiometricMath, BiometricVerification (+7 more)

### Community 6 - "org.springframework.security.oauth2.jwt.Jwt"
Cohesion: 0.12
Nodes (7): AttendanceController, SubjectController, EmailReportController, SendReportRequest, StudentController, EnrollmentRequest, ResetPasswordRequest

### Community 8 - "ReportEmailJobs.java"
Cohesion: 0.09
Nodes (3): PasswordRecovery, DemoSeed, RootAdminBootstrap

### Community 9 - "demo-domain.js"
Cohesion: 0.13
Nodes (29): Filters(), useCourseFilter(), DemoAttendancePage(), credentials(), save(), perform(), save(), command() (+21 more)

### Community 10 - "org.springframework.web.bind.annotation.GetMapping"
Cohesion: 0.15
Nodes (4): StudentPhotoController, JobController, HealthController, PageResult

### Community 11 - "Sessions"
Cohesion: 0.10
Nodes (9): AuthController, LoginRequest, PasswordRequest, RefreshRequest, PasswordChange, Sessions, LoginTokens, RefreshedToken (+1 more)

### Community 12 - "spring"
Cohesion: 0.06
Nodes (35): base-url, timeout-ms, jwt-key, reset-from, password, url, username, include-message (+27 more)

### Community 13 - "Button"
Cohesion: 0.30
Nodes (32): DemoCheckinTool(), DemoHomePage(), CourseDetail(), defaultRow(), DemoCatalogPage(), EntityForm(), names, PersonDetail() (+24 more)

### Community 14 - "integration"
Cohesion: 0.06
Nodes (34): DATABASE_PASSWORD, IRIAEGIS_DEMO_PASSWORD, POSTGRES_DB, POSTGRES_PASSWORD, POSTGRES_USER, env, runs-on, services (+26 more)

### Community 15 - "BiometricApiTest.java"
Cohesion: 0.09
Nodes (3): PhotoNormalizer, NormalizedImage, StudentCsvAndPayloadTest

### Community 16 - "Sổ tay Kiến thức AI Engineer & Computer Science — Dự án IriAegis"
Cohesion: 0.09
Nodes (22): 1. Face Alignment & Hình học Thị giác máy tính (Computer Vision), 2. Deep Metric Learning & Vì sao Mặt bạn vs Donald Trump lại ra "69%"?, 3.1. Xác minh 1:1 (Verification — `POST /attendance/verify`), 3.2. Nhận diện 1:N (Identification — Kiosk `POST /attendance/identify`), 3.3. Chống giả mạo — PAD (Chuẩn ISO/IEC 30107-3), 3. Đánh giá Hệ thống Sinh trắc học chuẩn Quốc tế (NIST FRTE & ISO/IEC 30107-3), 4. Cấu trúc dữ liệu & Tìm kiếm Vector (Computer Science — Algorithms), 5. Tối ưu Suy luận & Hệ thống ML (ML Systems / OS / Concurrency) (+14 more)

### Community 17 - "package.json"
Cohesion: 0.09
Nodes (28): devDependencies, ajv@^8.20.0, ajv-formats@^3.0.1, eslint@^10.14.0, @eslint/js@^10.0.1, globals@^17.14.0, @playwright/test@^1.65.0, prettier@^3.10.1 (+20 more)

### Community 18 - "StudentAuth"
Cohesion: 0.13
Nodes (10): AuthRateLimiter, Bucket, RecoveryController, ForgotRequest, ResetRequest, PublicCheckinController, StudentAuth, CredentialRow (+2 more)

### Community 19 - "Module"
Cohesion: 0.11
Nodes (9): Conv_block, Depth_Wise, Depth_Wise_SE, Flatten, L2Norm, Linear_block, Residual, ResidualSE (+1 more)

### Community 20 - "DemoReportsPage.jsx"
Cohesion: 0.19
Nodes (21): prepare(), classifyAttendance(), fold(), roster(), semesterReport(), statusLabel, statusTone, exportAttachment() (+13 more)

### Community 21 - "StudentPortal.jsx"
Cohesion: 0.29
Nodes (12): PublicCheckinPage(), submitFrame(), readStudentSession(), saveStudentSession(), studentRequest(), initials(), StudentLogin(), StudentPasswordCard() (+4 more)

### Community 22 - "pipeline.py"
Cohesion: 0.12
Nodes (7): MiniFASNet, MiniFASNetSE, MiniFASNetV1(), MiniFASNetV1SE(), MiniFASNetV2(), MiniFASNetV2SE(), sha256_file()

### Community 23 - "quality.yml"
Cohesion: 0.08
Nodes (23): concurrency, cancel-in-progress, group, jobs, quality, name, on, merge_group (+15 more)

### Community 24 - "@playwright/test"
Cohesion: 0.07
Nodes (25): @playwright/test, audit(), coverage, ajv, dereference(), document, duplicates, matchOperation() (+17 more)

### Community 25 - "ReportEmailJobs"
Cohesion: 0.13
Nodes (10): StudentTotal, ReportEmailJobs, Accepted, Pending, Result, TypeReference<>, JobSource, JobView (+2 more)

### Community 26 - "README.md"
Cohesion: 0.11
Nodes (17): 1. Cấu hình biến môi trường, 2. Khởi chạy, 3. HTTPS / TLS thật cho camera trên điện thoại (iPhone Safari), 4. Sao lưu và khôi phục PostgreSQL, 5. Kiểm chứng, Vận hành bằng Docker Compose, concurrency, cancel-in-progress (+9 more)

### Community 27 - "handoff.md"
Cohesion: 0.20
Nodes (3): Bản đồ source frontend, Nối backend Java, Đặt tên và chọn vị trí

### Community 28 - "org.springframework.jdbc.core.simple.JdbcClient"
Cohesion: 0.19
Nodes (6): Subjects, StudentCsvJobs, Accepted, Pending, Result, StudentPhotos

### Community 29 - "org.springframework.web.multipart.MultipartFile"
Cohesion: 0.15
Nodes (3): BiometricAttendanceController, StartSessionRequest, Handler

### Community 30 - "tools.jackson.databind.JsonNode"
Cohesion: 0.19
Nodes (3): Subject, SubjectInput, SubjectInputTest

### Community 31 - "Liveness nhóm 4 — Chuyển toàn bộ luồng kiểm tra sang Web"
Cohesion: 0.11
Nodes (19): 1. Bản đang dùng, 2. Luồng sử dụng, 3. Đối chiếu source Android → Web, 4. API MiniVision giữ nguyên, 5. Chạy và test bằng tay, 6. Kiểm thử và giới hạn thực tế, 7. Cập nhật nguồn nhóm 4 ngày 17/11/2026, Bản sửa báo nhầm “Chuyển động nhảy khung” (+11 more)

### Community 32 - "use-liveness-camera.js"
Cohesion: 0.22
Nodes (13): @mediapipe/tasks-vision, getCoverCrop(), cameraError(), usePhotoCamera(), checkPhoto(), LANDMARK_MODEL, LIVENESS_BASE_URL, predictLiveness() (+5 more)

### Community 33 - "test_pipeline.py"
Cohesion: 0.22
Nodes (9): cosine_similarity(), FaceBox, liveness_crop_bounds(), _encode_png(), test_embed_and_verify_reject_blank_or_corrupt_images(), test_embedding_extraction_unit_norm_and_thread_safety(), test_liveness_crop_bounds_clamps_within_image(), test_passive_liveness_backward_compatible() (+1 more)

### Community 34 - "AppRouter.jsx"
Cohesion: 0.27
Nodes (4): AppRouter(), PortalRouter, PublicCheckinPage, StudentPortal

### Community 35 - "landmark-input.js"
Cohesion: 0.20
Nodes (10): detectionRegion(), detectVisibleFaces(), normalizeDetections(), overlap(), clamp(), eyeAspectRatio(), EyeCalibration, readLandmarks() (+2 more)

### Community 36 - "Dialog"
Cohesion: 0.23
Nodes (14): Dialog(), ChevronRight, LogOut, MoreHorizontal, animateOverlay(), cancelOverlayMotion(), disclosures, overlays (+6 more)

### Community 37 - "BiometricError"
Cohesion: 0.21
Nodes (7): embed_face(), handle_biometric_error(), health(), predict_liveness(), verify_liveness_and_embed(), BiometricError, decode_image_bgr()

### Community 38 - "ApiError"
Cohesion: 0.26
Nodes (5): Attendance, Input, Receipt, WriteResult, ApiError

### Community 39 - "Accounts"
Cohesion: 0.20
Nodes (3): Accounts, Credential, Registration

### Community 40 - "liveness-flow.test.js"
Cohesion: 0.18
Nodes (8): 9. Lượt iPhone đạt trong file hỗ trợ số 3, checkFlashMetrics(), evaluateFlash(), FLASH_LIMITS, FLASH_PROFILE, FLASH_TIMING, FlashSampler, samples

### Community 41 - "IriAegis Web — Quy chuẩn giao diện và hướng dẫn cho thành viên"
Cohesion: 0.12
Nodes (17): 1. Mở bộ mẫu, 2. Quyết định thiết kế, 3. Cấu trúc source giao diện, 4. Token dùng chung, 5. Cách dùng component, 6. Camera và trạng thái nghiệp vụ, 7. Responsive, bàn phím và nội dung, 8. Checklist tự kiểm tra trước PR (+9 more)

### Community 42 - "useLivenessCamera"
Cohesion: 0.21
Nodes (11): lockCamera(), sampleFaceCore(), cameraMeasurementContext(), copy(), downloadFlashSupport(), flashSupportReport(), history, rememberFlashCheck() (+3 more)

### Community 43 - "benchmark.py"
Cohesion: 0.28
Nodes (3): _percentile(), run_benchmark(), BiometricPipeline

### Community 44 - "compose.yaml"
Cohesion: 0.12
Nodes (15): driver, driver, name, networks, app, data, services, volumes (+7 more)

### Community 45 - "main.jsx"
Cohesion: 0.13
Nodes (11): dependencies, @fontsource/be-vietnam-pro@^5.3.0, @mediapipe/tasks-vision@0.10.21, @phosphor-icons/react@^2.1.10, qrcode@^1.5.4, react@^19.0.0, react-dom@^19.0.0, @fontsource/be-vietnam-pro (+3 more)

### Community 46 - "Lộ trình 4 Chặng phát triển AI & CS"
Cohesion: 0.25
Nodes (8): Chặng AI-1 — Độ chính xác cốt lõi & Sửa dứt điểm lỗi Impostor Overlap (`69%`), Chặng AI-2 — Biometric Evaluation & Benchmark chuẩn Khoa học (Bằng chứng CV), Chặng AI-3 — Chống giả mạo đa tầng (Multi-scale PAD + Cryptographic Challenge), Chặng AI-4 — Computer Science & ML Systems (Vector Search + Concurrency + Quantization), Giao thức đánh giá & Quy tắc minh bạch cho CV, Kế hoạch AI Engineering, Computer Science & Bằng chứng Portfolio, Lộ trình 4 Chặng phát triển AI & CS, Vấn đề baseline đã phát hiện thực nghiệm

### Community 47 - "DemoControls.jsx"
Cohesion: 0.25
Nodes (12): DemoAuthPage(), submit(), FaceFlow(), verify(), go(), resizePhoto(), templates, DEMO_PASSWORD (+4 more)

### Community 49 - "compose-smoke"
Cohesion: 0.14
Nodes (14): env, name, runs-on, steps, timeout-minutes, DATABASE_PASSWORD, IRIAEGIS_BOOTSTRAP_ADMIN_EMAIL, IRIAEGIS_BOOTSTRAP_ADMIN_PASSWORD (+6 more)

### Community 50 - "db"
Cohesion: 0.14
Nodes (14): cpus, environment, image, init, mem_limit, networks, ports, restart (+6 more)

### Community 51 - "StudentPortalController"
Cohesion: 0.24
Nodes (3): StudentPortalController, LoginRequest, PasswordChangeRequest

### Community 52 - "Liveness Web: phản xạ ánh sáng từ chối người thật trên iPhone"
Cohesion: 0.15
Nodes (12): 10. Lỗi kết nối Cloudflare sau bước chụp — 17/11/2026, 1. Hiện tượng và số đo, 2. Điều kiện đã biết và phần còn thiếu, 3. Giả thuyết cần kiểm tra, 4. Dữ liệu có thể thu ngay từ Web, 5. Hướng phối hợp nhóm 4, 6. Trạng thái thay đổi frontend, 7. Thu số đo khi giao diện không bật debug — 16/11/2026 (+4 more)

### Community 53 - "FullLivenessCamera.jsx"
Cohesion: 0.31
Nodes (7): PhotoCamera(), FullLivenessCamera(), Camera, CameraOff, Check, RefreshCcw, X

### Community 54 - "EmailRecipients"
Cohesion: 0.33
Nodes (4): EmailRecipients, Input, ListResponse, Recipient

### Community 55 - "Đối chiếu Web với API nhóm 1"
Cohesion: 0.17
Nodes (12): 1. Kết quả, 2. Các phần thiếu / chưa khớp đã sửa, 3. Ma trận toàn bộ operation Web, 4. Có chức năng nào thừa không?, 5.1. Hai path bị khai báo trùng, 5.2. YAML và source backend cũ, 5.3. Các phần chưa có API, 5. Phần nhóm 1 cần chốt (+4 more)

### Community 56 - "Nhóm 5 → Nhóm 1: Chốt thông tin tích hợp API thật"
Cohesion: 0.17
Nodes (11): 1. Mục tiêu và tình trạng hiện tại, 2. Những thông tin cần bàn giao để bắt đầu kết nối, 3.1. Loại bỏ hai khai báo path trùng, 3.2. Giữ nhất quán với hợp đồng Web hiện có, 3. Các điểm cần thống nhất trong OpenAPI, 4. Các quy tắc nghiệp vụ cần xác nhận khi chạy thật, 5. Camera, ảnh và liveness: phần cần phối hợp thêm, 6. Những chức năng Android chưa có hợp đồng Web tương ứng (+3 more)

### Community 57 - "ai"
Cohesion: 0.18
Nodes (12): build, cpus, init, mem_limit, networks, restart, security_opt, build (+4 more)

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
Cohesion: 0.18
Nodes (11): environment, DATABASE_PASSWORD, DATABASE_URL, IRIAEGIS_AI_URL, IRIAEGIS_BOOTSTRAP_ADMIN_EMAIL, IRIAEGIS_BOOTSTRAP_ADMIN_PASSWORD, IRIAEGIS_DEMO_PASSWORD, IRIAEGIS_FORWARD_HEADERS (+3 more)

### Community 64 - "Phần hợp đồng đã nối"
Cohesion: 0.20
Nodes (9): Backend IriAegis, Chạy local, Email đặt lại mật khẩu, Người nhận và gửi email báo cáo, Nhập CSV sinh viên, Phần hợp đồng đã nối, Điểm danh thủ công và báo cáo, Đăng ký mẫu khuôn mặt và xác minh 1:1 (A01/A02) (+1 more)

### Community 65 - "Rà soát UX và bản Web kết nối server"
Cohesion: 0.20
Nodes (9): 1. Kết luận về trải nghiệm trước khi sửa, 2. Rà soát theo nhóm tác vụ, 3. Hai chế độ dữ liệu, 4. Các API đã có phía frontend, 5. Chạy và thay địa chỉ server, 6. Các điểm nhóm 1 cần chuẩn hóa, 7. Bản đồ code, 8. Kiểm thử và giới hạn xác nhận (+1 more)

### Community 66 - "README.md"
Cohesion: 0.10
Nodes (17): Dịch vụ AI Sinh trắc học IriAegis (`ai/`), Khởi chạy local (Python 3.10 + uv), Kiểm thử & Benchmark (A01), Thành phần & Model kế thừa, Bố cục điều hướng, Chuyển động tương tác, Kiểm tra, Màn điểm danh và form (+9 more)

### Community 67 - "tunnel"
Cohesion: 0.20
Nodes (10): web, tunnel, command, cpus, depends_on, image, mem_limit, networks (+2 more)

### Community 68 - "IriAegis — Hệ thống điểm danh sinh trắc học khuôn mặt"
Cohesion: 0.20
Nodes (10): 1. Chạy trọn bộ bằng Docker Compose, 2. Chạy phát triển cục bộ (Web + Java + AI), Cấu trúc thư mục & tài liệu, IriAegis — Hệ thống điểm danh sinh trắc học khuôn mặt, Khởi chạy nhanh, Kiến trúc hệ thống, Lệnh kiểm thử, Phạm vi kiểm chứng & giới hạn còn lại (+2 more)

### Community 69 - "DemoBackupPage.jsx"
Cohesion: 0.38
Nodes (7): decode(), decryptBackup(), encode(), encryptBackup(), keyFor(), exportBackup(), Save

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

### Community 77 - "StudentPortalService"
Cohesion: 0.38
Nodes (4): StudentPortalService, AttendanceItem, CourseProgress, Dashboard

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

### Community 83 - "isFaceInsideGuide"
Cohesion: 0.67
Nodes (3): faceGuide(), isFaceInsideGuide(), FaceGuide()

### Community 84 - "Ponytail"
Cohesion: 0.40
Nodes (4): Before you write, Levels, Ponytail, The smallest complete change

### Community 85 - "Quy tắc phát triển IriAegis"
Cohesion: 0.50
Nodes (4): Cách làm việc, Giao diện, Quy tắc phát triển IriAegis, Đọc code và kiểm thử theo phạm vi

### Community 86 - "Môi trường và đường phát hành"
Cohesion: 0.40
Nodes (5): Khi release lỗi, Kế hoạch kiểm thử, CI/CD và vận hành, Môi trường và đường phát hành, Pipeline theo sự kiện, Quan sát và quản trị dữ liệu

### Community 88 - "PortalRouter.jsx"
Cohesion: 0.70
Nodes (4): readMode(), PortalRouter(), DemoPortal(), ServerPortal()

### Community 91 - "ADR 0003: Xác minh danh tính 1:1 gắn phiên điểm danh và baseline MobileFaceNet 192 chiều"
Cohesion: 0.50
Nodes (3): ADR 0003: Xác minh danh tính 1:1 gắn phiên điểm danh và baseline MobileFaceNet 192 chiều, Bối cảnh, Quyết định

### Community 92 - "Kiến trúc đích và nền code"
Cohesion: 0.50
Nodes (4): Biên module và dữ liệu, Hợp đồng và ranh giới tin cậy, Kiến trúc đích và nền code, Những quyết định cần chốt đúng lúc

### Community 93 - "Kế hoạch giao sản phẩm"
Cohesion: 0.50
Nodes (4): Backlog và thứ tự bàn giao, Kế hoạch giao sản phẩm, Quy trình solo từ yêu cầu tới nghiệm thu, Sprint đầu có thể giao ngay

### Community 94 - "Bàn giao giữa người phát triển và coding agent"
Cohesion: 0.50
Nodes (4): Bàn giao giữa người phát triển và coding agent, Khởi động một phiên trên bất kỳ nền tảng nào, Mẫu giao việc cho phiên mới, Trạng thái ngày 28/11/2026

## Knowledge Gaps
- **1 isolated node(s):** `vn.iriaegis:iriaegis-backend`
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 537 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **19 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Checkpoint cho issue đang làm` connect `org.junit.jupiter.api.Test` to `ReportEmailJobs`, `SecurityConfig.java`, `tools.jackson.databind.JsonNode`, `Bàn giao giữa người phát triển và coding agent`?**
  _High betweenness centrality (0.337) - this node is a cross-community bridge._
- **What connects `vn.iriaegis:iriaegis-backend` to the rest of the system?**
  _1 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `useTask` be split into smaller, more focused modules?**
  _Cohesion score 0.05819555975436939 - nodes in this community are weakly interconnected._
- **Why does `Bàn giao giữa người phát triển và coding agent` connect `Bàn giao giữa người phát triển và coding agent` to `handoff.md`?**
  _High betweenness centrality (0.337) - this node is a cross-community bridge._
- **Should `org.junit.jupiter.api.Test` be split into smaller, more focused modules?**
  _Cohesion score 0.0806697108066971 - nodes in this community are weakly interconnected._
- **Why does `Khởi động một phiên trên bất kỳ nền tảng nào` connect `Bàn giao giữa người phát triển và coding agent` to `org.junit.jupiter.api.Test`?**
  _High betweenness centrality (0.337) - this node is a cross-community bridge._
- **Should `icons.js` be split into smaller, more focused modules?**
  _Cohesion score 0.08192090395480225 - nodes in this community are weakly interconnected._