# Graph Report - iris-aegis-web  (2026-12-01)

## Corpus Check
- 288 files · ~166,782 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 26 file(s) not represented in the graph (top: .css 11, (none) 10, .csv 1)

## Summary
- 2191 nodes · 6722 edges · 118 communities (91 shown, 27 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 333 edges (avg confidence: 0.86)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `c288946a`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Field
- ClassroomV2ApiTest.java
- demo-domain.js
- Account
- SecurityConfig.java
- BiometricVerification
- org.springframework.security.oauth2.jwt.Jwt
- uuid
- ReportEmailJobs.java
- EmailRecipients
- org.springframework.web.bind.annotation.GetMapping
- Sessions
- spring
- ServerAttendancePage.jsx
- integration
- api-contract.js
- Giáo trình Chuyên sâu AI Engineer & Computer Science cho Full-Stack Developer — Dự án IriAegis
- package.json
- numpy
- Module
- test_pipeline.py
- StudentPortal.jsx
- Button
- quality.yml
- server-fixture.js
- eval_pad.py
- docker-smoke.yml
- handoff.md
- org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
- LivenessChallengeService
- .invalid
- Liveness nhóm 4 — Chuyển toàn bộ luồng kiểm tra sang Web
- use-photo-camera.js
- StudentCsvJobs
- 2. Chi tiết Kế hoạch Triển khai 4 Chặng (Đã hiệu chỉnh thực tế)
- landmark-input.js
- icons.js
- ApiError.java
- openapi-contract.mjs
- Dialog
- liveness-flow.test.js
- IriAegis Web — Quy chuẩn giao diện và hướng dẫn cho thành viên
- ref_node_assert
- main.py
- compose.yaml
- main.jsx
- @playwright/test
- liveness.spec.js
- ClassSessions
- compose-smoke
- db
- StudentAuth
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
- pathlib
- ADR 0002: Hàng đợi tác vụ nền và điểm danh idempotent trên PostgreSQL
- .prettierrc.json
- IriAegis — Lộ trình phát triển cá nhân
- IriAegisApplication.java
- ADR 0001: Kiến trúc Vertical Slice với Spring Boot 4 và JdbcClient
- org.springframework.web.multipart.MultipartFile
- Ponytail
- numpy
- Môi trường và đường phát hành
- Attendance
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
- `9. Lượt iPhone đạt trong file hỗ trợ số 3` --references--> `evaluateFlash()`  [INFERRED]
  docs/archive/BAO-CAO-LIVENESS-IOS.md → src/liveness/flash-challenge.js
- `Những gì xác nhận được` --references--> `evaluateFlash()`  [INFERRED]
  docs/archive/BAO-CAO-LIVENESS-IOS.md → src/liveness/flash-challenge.js
- `Điểm dừng AI-3 (2026-12-01 — Multi-Scale ONNX PAD + Bỏ PyTorch + Signed Flash-Order Challenge)` --references--> `FlashSampler`  [INFERRED]
  docs/engineering/handoff.md → src/liveness/flash-challenge.js
- `Đặt tên và chọn vị trí` --references--> `useServerResource()`  [INFERRED]
  docs/engineering/SOURCE-MAP.md → src/server/api/use-server-resource.js
- `Phần đã chuyển sang Web` --references--> `isFaceInsideGuide()`  [INFERRED]
  docs/engineering/LIVENESS.md → src/liveness/face-guide.js

## Import Cycles
- None detected.

## Communities (118 total, 27 thin omitted)

### Community 0 - "Field"
Cohesion: 0.20
Nodes (33): react, changeMode(), ConnectionForm(), ServerAuthPage(), ServerProfilePage(), Context, useServer(), entities (+25 more)

### Community 2 - "demo-domain.js"
Cohesion: 0.10
Nodes (45): Filters(), useCourseFilter(), DemoAttendancePage(), credentials(), classifyAttendance(), command(), dateLabel(), DEMO_PASSWORD (+37 more)

### Community 3 - "Account"
Cohesion: 0.09
Nodes (9): Account, Accounts, Credential, Registration, StudentPhotos, Students, Input, Membership (+1 more)

### Community 4 - "SecurityConfig.java"
Cohesion: 0.09
Nodes (3): PasswordConfig, SecurityConfig, RequestIdFilter

### Community 5 - "BiometricVerification"
Cohesion: 0.16
Nodes (11): BiometricMath, ModelProfile, BiometricVerification, ClaimedSession, EnrollmentResult, IdentifiedCheckin, SessionIssued, StoredTemplate (+3 more)

### Community 6 - "org.springframework.security.oauth2.jwt.Jwt"
Cohesion: 0.11
Nodes (6): AttendanceController, StudentController, EnrollmentRequest, ResetPasswordRequest, Student, PageResult

### Community 8 - "ReportEmailJobs.java"
Cohesion: 0.13
Nodes (8): ReportEmailJobs, Accepted, Pending, Result, TypeReference<>, JobSource, JobView, Quyết định

### Community 9 - "EmailRecipients"
Cohesion: 0.22
Nodes (6): EmailRecipients, Input, ListResponse, Recipient, EmailReportController, SendReportRequest

### Community 10 - "org.springframework.web.bind.annotation.GetMapping"
Cohesion: 0.20
Nodes (3): ClassSessionController, OpenRequest, SubjectController

### Community 11 - "Sessions"
Cohesion: 0.09
Nodes (11): AdminController, AuthController, LoginRequest, PasswordRequest, RefreshRequest, PasswordChange, Sessions, LoginTokens (+3 more)

### Community 12 - "spring"
Cohesion: 0.06
Nodes (35): base-url, timeout-ms, jwt-key, reset-from, password, url, username, include-message (+27 more)

### Community 13 - "ServerAttendancePage.jsx"
Cohesion: 0.11
Nodes (34): ApiError, listResult(), queryString(), unwrap(), sortValue(), displayDate(), today(), readAllPages() (+26 more)

### Community 14 - "integration"
Cohesion: 0.06
Nodes (34): DATABASE_PASSWORD, IRIAEGIS_DEMO_PASSWORD, POSTGRES_DB, POSTGRES_PASSWORD, POSTGRES_USER, env, runs-on, services (+26 more)

### Community 15 - "api-contract.js"
Cohesion: 0.25
Nodes (12): API_PROFILE, attendanceBody(), changePasswordBody(), entityBody(), legacySource, loginBody(), nonempty(), pick() (+4 more)

### Community 16 - "Giáo trình Chuyên sâu AI Engineer & Computer Science cho Full-Stack Developer — Dự án IriAegis"
Cohesion: 0.07
Nodes (30): 1.1. Tại sao cắt bounding box (`ai/pipeline.py` hiện tại) phá hỏng độ chính xác?, 1.2. Toán học của 5-Point Similarity Transform (Thuật toán Umeyama 1991), 1.3. Face Quality Assessment (FQA) — Cổng lọc đầu vào trước khi chạy AI, 2.1. Từ Classification truyền thống đến Open-Set Metric Learning, 2.2. ArcFace Loss (Deng et al., CVPR 2019) hoạt động như thế nào?, 2.3. Giải phẫu vụ "Mặt bạn vs Donald Trump = 69%" và lỗi nghiệp vụ ẩn sau nó, 2.4. Score Calibration — Biến Cosine thành Xác suất có ý nghĩa thật, 3.1. Xác minh 1:1 (Verification) — Các chỉ số bắt buộc phải thuộc lòng (+22 more)

### Community 17 - "package.json"
Cohesion: 0.09
Nodes (28): devDependencies, ajv@^8.20.0, ajv-formats@^3.0.1, eslint@^10.14.0, @eslint/js@^10.0.1, globals@^17.14.0, @playwright/test@^1.65.0, prettier@^3.10.1 (+20 more)

### Community 18 - "numpy"
Cohesion: 0.15
Nodes (25): main(), _plot_platt_reliability(), _plot_roc_and_det(), _plot_score_distributions(), run_verification_benchmark(), _score_pairs(), _ten_fold_cv_accuracy(), apply_platt() (+17 more)

### Community 19 - "Module"
Cohesion: 0.09
Nodes (20): Conv_block, Depth_Wise, Depth_Wise_SE, Flatten, L2Norm, Linear_block, MiniFASNet, MiniFASNetSE (+12 more)

### Community 20 - "test_pipeline.py"
Cohesion: 0.21
Nodes (9): cosine_similarity(), FaceBox, liveness_crop_bounds(), _encode_png(), test_embed_and_verify_reject_blank_or_corrupt_images(), test_embedding_extraction_unit_norm_and_thread_safety(), test_liveness_crop_bounds_clamps_within_image(), test_passive_liveness_backward_compatible() (+1 more)

### Community 21 - "StudentPortal.jsx"
Cohesion: 0.09
Nodes (32): AppRouter(), PortalRouter, PublicCheckinPage, StudentPortal, appendLivenessChallenge(), createApiClient(), refresh(), request() (+24 more)

### Community 22 - "Button"
Cohesion: 0.12
Nodes (57): CameraCapture(), save(), DemoCheckinTool(), perform(), DemoHomePage(), DemoAuthPage(), submit(), CourseDetail() (+49 more)

### Community 23 - "quality.yml"
Cohesion: 0.08
Nodes (23): concurrency, cancel-in-progress, group, jobs, quality, name, on, merge_group (+15 more)

### Community 24 - "server-fixture.js"
Cohesion: 0.26
Nodes (6): matchOperation(), requestErrors(), attendance(), actor, fixture(), login()

### Community 25 - "eval_pad.py"
Cohesion: 0.10
Nodes (23): build_verification_pairs(), _lfw_image_path(), load_lfw_official_pairs(), load_manifest(), PairRecord, SampleRecord, split_subject_disjoint(), _build_threshold_sweep() (+15 more)

### Community 26 - "docker-smoke.yml"
Cohesion: 0.11
Nodes (17): 1. Cấu hình biến môi trường, 2. Khởi chạy, 3. HTTPS / TLS thật cho camera trên điện thoại (iPhone Safari), 4. Sao lưu và khôi phục PostgreSQL, 5. Kiểm chứng, Vận hành bằng Docker Compose, concurrency, cancel-in-progress (+9 more)

### Community 27 - "handoff.md"
Cohesion: 0.17
Nodes (5): Bàn giao giữa người phát triển và coding agent, Trạng thái ngày 28/11/2026, Bản đồ source frontend, Nối backend Java, Đặt tên và chọn vị trí

### Community 28 - "org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder"
Cohesion: 0.11
Nodes (6): StudentPortalService, AttendanceItem, CourseProgress, Dashboard, DemoSeed, RootAdminBootstrap

### Community 29 - "LivenessChallengeService"
Cohesion: 0.14
Nodes (7): BiometricAttendanceController, StartSessionRequest, LivenessChallengeController, LivenessChallengeService, IssuedChallenge, StoredChallenge, HealthController

### Community 30 - ".invalid"
Cohesion: 0.17
Nodes (3): Subject, SubjectInput, QueryParams

### Community 31 - "Liveness nhóm 4 — Chuyển toàn bộ luồng kiểm tra sang Web"
Cohesion: 0.11
Nodes (19): 1. Bản đang dùng, 2. Luồng sử dụng, 3. Đối chiếu source Android → Web, 4. API MiniVision giữ nguyên, 5. Chạy và test bằng tay, 6. Kiểm thử và giới hạn thực tế, 7. Cập nhật nguồn nhóm 4 ngày 17/11/2026, Bản sửa báo nhầm “Chuyển động nhảy khung” (+11 more)

### Community 32 - "use-photo-camera.js"
Cohesion: 0.23
Nodes (12): cameraError(), usePhotoCamera(), checkPhoto(), LIVENESS_BASE_URL, predictLiveness(), requestLivenessChallenge(), validateLivenessResult(), getLivenessCrop() (+4 more)

### Community 33 - "StudentCsvJobs"
Cohesion: 0.13
Nodes (5): CsvPayload, StudentCsv, StudentCsvJobs, Pending, Result

### Community 34 - "2. Chi tiết Kế hoạch Triển khai 4 Chặng (Đã hiệu chỉnh thực tế)"
Cohesion: 0.15
Nodes (13): 1. Hiện trạng Baseline vs Kiến trúc Đích, 2. Chi tiết Kế hoạch Triển khai 4 Chặng (Đã hiệu chỉnh thực tế), 3. Ánh xạ Thành quả → CV / Portfolio (Chỉ điền số đo thật sau mỗi chặng), CHẶNG AI-1 — Độ chính xác Cốt lõi & Ablation Thực nghiệm (`69%` Impostor Overlap), CHẶNG AI-2 — Bộ Đánh giá Sinh trắc học 2 Track (`ai/eval/`) — Số liệu Thật cho CV, CHẶNG AI-3 — Multi-scale ONNX PAD + Signed Flash-Order Challenge Nonce, CHẶNG AI-4 — Computer Science & ML Systems (`pgvector` HNSW + Concurrency + INT8 Quantization), Danh sách hạng mục kỹ thuật (+5 more)

### Community 35 - "landmark-input.js"
Cohesion: 0.21
Nodes (9): @mediapipe/tasks-vision@0.10.21, @mediapipe/tasks-vision, clamp(), eyeAspectRatio(), EyeCalibration, LANDMARK_MODEL, readLandmarks(), angleDistance() (+1 more)

### Community 36 - "icons.js"
Cohesion: 0.08
Nodes (44): ComponentsExample(), Example(), colors, Foundation(), Guide(), items, Showcase(), courses (+36 more)

### Community 38 - "openapi-contract.mjs"
Cohesion: 0.19
Nodes (12): audit(), coverage, ajv, dereference(), document, duplicates, operations, responseErrors() (+4 more)

### Community 39 - "Dialog"
Cohesion: 0.23
Nodes (13): ChevronRight, LogOut, MoreHorizontal, animateOverlay(), cancelOverlayMotion(), disclosures, overlays, reduceMotion() (+5 more)

### Community 40 - "liveness-flow.test.js"
Cohesion: 0.15
Nodes (9): checkFlashMetrics(), evaluateFlash(), FLASH_LIMITS, FLASH_PROFILE, FLASH_TIMING, FlashSampler, lockCamera(), sampleRGB (+1 more)

### Community 41 - "IriAegis Web — Quy chuẩn giao diện và hướng dẫn cho thành viên"
Cohesion: 0.12
Nodes (17): 1. Mở bộ mẫu, 2. Quyết định thiết kế, 3. Cấu trúc source giao diện, 4. Token dùng chung, 5. Cách dùng component, 6. Camera và trạng thái nghiệp vụ, 7. Responsive, bàn phím và nội dung, 8. Checklist tự kiểm tra trước PR (+9 more)

### Community 42 - "ref_node_assert"
Cohesion: 0.25
Nodes (7): getCoverCrop(), detectionRegion(), detectVisibleFaces(), normalizeDetections(), overlap(), faceGuide(), isFaceInsideGuide()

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

### Community 51 - "StudentAuth"
Cohesion: 0.09
Nodes (13): AuthRateLimiter, Bucket, RecoveryController, ForgotRequest, ResetRequest, PublicCheckinController, StudentAuth, CredentialRow (+5 more)

### Community 52 - "Liveness Web: phản xạ ánh sáng từ chối người thật trên iPhone"
Cohesion: 0.14
Nodes (13): 10. Lỗi kết nối Cloudflare sau bước chụp — 17/11/2026, 1. Hiện tượng và số đo, 2. Điều kiện đã biết và phần còn thiếu, 3. Giả thuyết cần kiểm tra, 4. Dữ liệu có thể thu ngay từ Web, 5. Hướng phối hợp nhóm 4, 6. Trạng thái thay đổi frontend, 7. Thu số đo khi giao diện không bật debug — 16/11/2026 (+5 more)

### Community 53 - "FullLivenessCamera.jsx"
Cohesion: 0.30
Nodes (8): PhotoCamera(), FaceGuide(), FullLivenessCamera(), Camera, CameraOff, Check, RefreshCcw, X

### Community 54 - "org.junit.jupiter.api.Test"
Cohesion: 0.26
Nodes (3): AuthApiTest, StudentCsvAndPayloadTest, EnrollmentApiTest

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

### Community 77 - "pathlib"
Cohesion: 0.31
Nodes (3): main(), _plot_identification(), run_identification_benchmark()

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
Cohesion: 0.22
Nodes (10): assess_face_quality(), estimate_head_pose(), measure_blur_and_brightness(), _frontal_landmarks(), _good_5pts(), _Lm, test_assess_face_quality_accepts_sharp_frontal_lit_face(), test_assess_face_quality_rejects_blurry_and_dark_and_small_faces() (+2 more)

### Community 86 - "Môi trường và đường phát hành"
Cohesion: 0.40
Nodes (5): Khi release lỗi, Kế hoạch kiểm thử, CI/CD và vận hành, Môi trường và đường phát hành, Pipeline theo sự kiện, Quan sát và quản trị dữ liệu

### Community 87 - "Attendance"
Cohesion: 0.15
Nodes (7): Attendance, Input, Receipt, StudentTotal, Summary, WriteResult, ReportEmailCsvTest

### Community 88 - "AbstractApiTest"
Cohesion: 0.17
Nodes (5): AbstractApiTest, AttendanceApiTest, EmailReportApiTest, SubjectApiTest, Checkpoint cho issue đang làm

### Community 89 - "BiometricError"
Cohesion: 0.09
Nodes (12): extract_5pts_from_mediapipe(), BiometricError, crop_for_scale(), MultiScaleOnnxPad, PadBox, _softmax(), sha256_file(), _Lm (+4 more)

### Community 90 - ".classSessionKiosk1ToNRotatingQrAndStudentPortalWorkEndToEnd"
Cohesion: 0.23
Nodes (5): AiClient, EmbedResult, VerifyProbe, BiometricApiTest, ClassroomV2ApiTest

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
Cohesion: 0.12
Nodes (13): download_all(), _download_with_resume(), main(), resolve_lfw_images_root(), sha256_file(), extract_lfw(), _gather_target_images(), _l2_normalize() (+5 more)

### Community 107 - "BiometricPipeline"
Cohesion: 0.14
Nodes (12): align_face_112(), _percentile(), run_benchmark(), calibrate_similarity(), load_calibration_profiles(), _extract_aligned_192(), _extract_unaligned_192(), run_ablation() (+4 more)

### Community 108 - "Khởi động một phiên trên bất kỳ nền tảng nào"
Cohesion: 0.33
Nodes (5): BiometricMathTest, Khởi động một phiên trên bất kỳ nền tảng nào, Mẫu giao việc cho phiên mới, Điểm dừng AI-1 (2026-12-01 — 5-pt Umeyama + FQA + ArcFace 512-D ONNX + Platt Calibration), Điểm dừng AI-3 (2026-12-01 — Multi-Scale ONNX PAD + Bỏ PyTorch + Signed Flash-Order Challenge)

### Community 109 - "IriAegis Model Card"
Cohesion: 0.33
Nodes (5): 1. Face Embedding Encoder (Primary): `w600k_mbf.onnx`, 2. Face Embedding Encoder (Legacy Baseline & Rollback): `mobile_face_net.tflite`, 3. Passive Presentation Attack Detection (PAD): Multi-Scale ONNX Ensemble, 4. Face Landmark Detector: `public/models/face-landmarker/face_landmarker.task`, IriAegis Model Card

### Community 110 - "Quy tắc phát triển IriAegis"
Cohesion: 0.50
Nodes (4): Cách làm việc, Giao diện, Quy tắc phát triển IriAegis, Đọc code và kiểm thử theo phạm vi

### Community 111 - "liveness-support.test.js"
Cohesion: 0.23
Nodes (9): sampleFaceCore(), cameraMeasurementContext(), copy(), downloadFlashSupport(), flashSupportReport(), history, rememberFlashCheck(), useLivenessCamera() (+1 more)

### Community 116 - "PortalRouter.jsx"
Cohesion: 0.60
Nodes (4): readMode(), PortalRouter(), DemoPortal(), ServerPortal()

## Knowledge Gaps
- **1 isolated node(s):** `vn.iriaegis:iriaegis-backend`
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 600 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **27 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Khởi động một phiên trên bất kỳ nền tảng nào` connect `Khởi động một phiên trên bất kỳ nền tảng nào` to `AbstractApiTest`, `eval_pad.py`, `handoff.md`?**
  _High betweenness centrality (0.404) - this node is a cross-community bridge._
- **What connects `vn.iriaegis:iriaegis-backend` to the rest of the system?**
  _1 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `ClassroomV2ApiTest.java` be split into smaller, more focused modules?**
  _Cohesion score 0.0944741532976827 - nodes in this community are weakly interconnected._
- **Why does `FlashSampler` connect `liveness-flow.test.js` to `landmark-input.js`, `Khởi động một phiên trên bất kỳ nền tảng nào`, `liveness-support.test.js`?**
  _High betweenness centrality (0.301) - this node is a cross-community bridge._
- **Should `demo-domain.js` be split into smaller, more focused modules?**
  _Cohesion score 0.09984639016897082 - nodes in this community are weakly interconnected._
- **Why does `Điểm dừng AI-3 (2026-12-01 — Multi-Scale ONNX PAD + Bỏ PyTorch + Signed Flash-Order Challenge)` connect `Khởi động một phiên trên bất kỳ nền tảng nào` to `liveness-flow.test.js`?**
  _High betweenness centrality (0.297) - this node is a cross-community bridge._
- **Should `Account` be split into smaller, more focused modules?**
  _Cohesion score 0.0903954802259887 - nodes in this community are weakly interconnected._