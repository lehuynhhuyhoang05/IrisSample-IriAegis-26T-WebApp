# Graph Report - iris-aegis-web  (2026-12-01)

## Corpus Check
- 281 files · ~163,707 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 26 file(s) not represented in the graph (top: .css 11, (none) 10, .csv 1)

## Summary
- 2134 nodes · 6527 edges · 119 communities (93 shown, 26 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 313 edges (avg confidence: 0.86)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `f003bb64`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Field
- demo-domain.js
- Account
- SecurityConfig.java
- BiometricVerification
- org.springframework.security.oauth2.jwt.Jwt
- uuid
- ReportEmailJobs.java
- ServerSessionProvider.jsx
- org.springframework.web.bind.annotation.GetMapping
- Sessions
- spring
- ServerAttendancePage.jsx
- integration
- ServerEntityForm.jsx
- Giáo trình Chuyên sâu AI Engineer & Computer Science cho Full-Stack Developer — Dự án IriAegis
- package.json
- numpy
- Module
- ClassroomSessionPanel.jsx
- StudentPortal.jsx
- Button
- quality.yml
- server-fixture.js
- eval_pad.py
- docker-smoke.yml
- handoff.md
- org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
- org.springframework.web.bind.annotation.PostMapping
- .invalid
- Liveness nhóm 4 — Chuyển toàn bộ luồng kiểm tra sang Web
- use-photo-camera.js
- StudentCsvJobs
- 2. Chi tiết Kế hoạch Triển khai 4 Chặng (Đã hiệu chỉnh thực tế)
- landmark-input.js
- icons.js
- ServerAttendancePage.jsx
- openapi-contract.mjs
- Dialog
- liveness-flow.test.js
- IriAegis Web — Quy chuẩn giao diện và hướng dẫn cho thành viên
- use-liveness-camera.js
- BiometricPipeline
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
- Thiết kế IriAegis Web
- tunnel
- IriAegis — Hệ thống điểm danh sinh trắc học khuôn mặt
- DemoControls.jsx
- LivenessStateMachine
- MutableClock
- Đối chiếu chức năng Android và Web
- healthcheck
- environment
- updates
- StudentCsvJobs
- DemoProvider
- ADR 0002: Hàng đợi tác vụ nền và điểm danh idempotent trên PostgreSQL
- .prettierrc.json
- IriAegis — Lộ trình phát triển cá nhân
- IriAegisApplication.java
- ADR 0001: Kiến trúc Vertical Slice với Spring Boot 4 và JdbcClient
- Báo cáo Đánh giá Sinh trắc học 2 Track — Chặng AI-2 (IriAegis)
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
- ApiError
- extract_lfw.py
- eval_identification.py
- BiometricMathTest.java
- IriAegis Model Card
- Quy tắc phát triển IriAegis
- liveness-support.test.js
- backup-crypto.js
- on
- PortalRouter.jsx
- HealthController

## God Nodes (most connected - your core abstractions)
1. `Button()` - 84 edges
2. `ApiError` - 73 edges
3. `Account` - 64 edges
4. `Field()` - 60 edges
5. `useTask()` - 54 edges
6. `Sessions` - 52 edges
7. `react` - 50 edges
8. `Dialog()` - 47 edges
9. `PageHeader()` - 46 edges
10. `BiometricVerification` - 39 edges

## Surprising Connections (you probably didn't know these)
- `1. Phạm vi & Thiết kế Thực nghiệm (Tuân thủ `iriaegis-ai-evaluation`)` --references--> `split_subject_disjoint()`  [INFERRED]
  docs/engineering/eval-report.md → ai/eval/dataset.py
- `Đặt tên và chọn vị trí` --references--> `useServerResource()`  [INFERRED]
  docs/engineering/SOURCE-MAP.md → src/server/api/use-server-resource.js
- `Những gì xác nhận được` --references--> `evaluateFlash()`  [INFERRED]
  docs/archive/BAO-CAO-LIVENESS-IOS.md → src/liveness/flash-challenge.js
- `Phần đã chuyển sang Web` --references--> `isFaceInsideGuide()`  [INFERRED]
  docs/engineering/LIVENESS.md → src/liveness/face-guide.js
- `Checkpoint cho issue đang làm` --references--> `SubjectInput`  [INFERRED]
  docs/engineering/handoff.md → backend/src/main/java/vn/iriaegis/catalog/SubjectInput.java

## Import Cycles
- None detected.

## Communities (119 total, 26 thin omitted)

### Community 0 - "Field"
Cohesion: 0.22
Nodes (21): react, changeMode(), ConnectionForm(), ServerAuthPage(), ServerProfilePage(), useServer(), ServerDetailPage(), StudentPhotoDialog() (+13 more)

### Community 2 - "demo-domain.js"
Cohesion: 0.13
Nodes (39): Filters(), useCourseFilter(), DemoAttendancePage(), credentials(), FaceFlow(), verify(), classifyAttendance(), command() (+31 more)

### Community 3 - "Account"
Cohesion: 0.10
Nodes (9): Account, Accounts, Credential, Registration, EnrollmentRequest, Students, Input, Membership (+1 more)

### Community 4 - "SecurityConfig.java"
Cohesion: 0.09
Nodes (3): PasswordConfig, SecurityConfig, RequestIdFilter

### Community 5 - "BiometricVerification"
Cohesion: 0.16
Nodes (11): BiometricMath, ModelProfile, BiometricVerification, ClaimedSession, EnrollmentResult, IdentifiedCheckin, SessionIssued, StoredTemplate (+3 more)

### Community 6 - "org.springframework.security.oauth2.jwt.Jwt"
Cohesion: 0.12
Nodes (6): AttendanceController, SubjectController, EmailReportController, SendReportRequest, StudentController, ResetPasswordRequest

### Community 8 - "ReportEmailJobs.java"
Cohesion: 0.10
Nodes (8): StudentTotal, Summary, PasswordRecovery, ReportEmailJobs, Pending, Result, TypeReference<>, ReportEmailCsvTest

### Community 9 - "ServerSessionProvider.jsx"
Cohesion: 0.23
Nodes (16): createApiClient(), refresh(), request(), send(), normalizeBaseURL(), DEFAULT_API_URL, readBaseURL(), loginBody() (+8 more)

### Community 11 - "Sessions"
Cohesion: 0.09
Nodes (12): ClassSessionController, OpenRequest, AdminController, AuthController, LoginRequest, PasswordRequest, RefreshRequest, Sessions (+4 more)

### Community 12 - "spring"
Cohesion: 0.06
Nodes (35): base-url, timeout-ms, jwt-key, reset-from, password, url, username, include-message (+27 more)

### Community 13 - "ServerAttendancePage.jsx"
Cohesion: 0.26
Nodes (18): ApiError, listResult(), queryString(), sortValue(), displayDate(), readAllPages(), useServerResource(), ServerCatalogPage() (+10 more)

### Community 14 - "integration"
Cohesion: 0.06
Nodes (34): DATABASE_PASSWORD, IRIAEGIS_DEMO_PASSWORD, POSTGRES_DB, POSTGRES_PASSWORD, POSTGRES_USER, env, runs-on, services (+26 more)

### Community 15 - "ServerEntityForm.jsx"
Cohesion: 0.15
Nodes (22): API_PROFILE, changePasswordBody(), entityBody(), legacySource, nonempty(), pick(), reportBody(), resetBody() (+14 more)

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
Nodes (14): Conv_block, Depth_Wise, Depth_Wise_SE, Flatten, L2Norm, Linear_block, MiniFASNet, MiniFASNetSE (+6 more)

### Community 20 - "ClassroomSessionPanel.jsx"
Cohesion: 0.27
Nodes (8): today(), ClassroomSessionPanel(), refresh(), hasStoredSessionFlag(), KioskDialog(), QrProjectorDialog(), sessionFlagKey(), setStoredSessionFlag()

### Community 21 - "StudentPortal.jsx"
Cohesion: 0.13
Nodes (17): AppRouter(), PortalRouter, PublicCheckinPage, StudentPortal, CameraCapture(), PublicCheckinPage(), submitFrame(), readStudentSession() (+9 more)

### Community 22 - "Button"
Cohesion: 0.25
Nodes (37): DemoCheckinTool(), DemoHomePage(), DemoAuthPage(), CourseDetail(), defaultRow(), DemoCatalogPage(), EntityForm(), names (+29 more)

### Community 23 - "quality.yml"
Cohesion: 0.08
Nodes (23): concurrency, cancel-in-progress, group, jobs, quality, name, on, merge_group (+15 more)

### Community 24 - "server-fixture.js"
Cohesion: 0.26
Nodes (6): matchOperation(), requestErrors(), attendance(), actor, fixture(), login()

### Community 25 - "eval_pad.py"
Cohesion: 0.12
Nodes (18): build_verification_pairs(), _lfw_image_path(), load_lfw_official_pairs(), load_manifest(), PairRecord, SampleRecord, split_subject_disjoint(), _load_local_sanity_records() (+10 more)

### Community 26 - "docker-smoke.yml"
Cohesion: 0.08
Nodes (20): Dịch vụ AI Sinh trắc học IriAegis (`ai/`), Khởi chạy local (Python 3.10 + uv), Kiểm thử & Benchmark (A01), Thành phần & Model kế thừa, Design token trích xuất từ Android, Nguồn và phạm vi, Quy chuẩn Web tuần 2, Tài nguyên đã sử dụng trên Web (+12 more)

### Community 27 - "handoff.md"
Cohesion: 0.18
Nodes (4): Kế hoạch kiểm thử, CI/CD và vận hành, Bản đồ source frontend, Nối backend Java, Đặt tên và chọn vị trí

### Community 28 - "org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder"
Cohesion: 0.10
Nodes (8): PasswordChange, StudentPhotos, StudentPortalService, AttendanceItem, CourseProgress, Dashboard, DemoSeed, RootAdminBootstrap

### Community 29 - "org.springframework.web.bind.annotation.PostMapping"
Cohesion: 0.15
Nodes (3): BiometricAttendanceController, StartSessionRequest, StudentPhotoController

### Community 30 - ".invalid"
Cohesion: 0.11
Nodes (8): Subject, SubjectInput, Subjects, EmailRecipients, Input, ListResponse, Recipient, Accepted

### Community 31 - "Liveness nhóm 4 — Chuyển toàn bộ luồng kiểm tra sang Web"
Cohesion: 0.10
Nodes (19): 1. Bản đang dùng, 2. Luồng sử dụng, 3. Đối chiếu source Android → Web, 4. API MiniVision giữ nguyên, 5. Chạy và test bằng tay, 6. Kiểm thử và giới hạn thực tế, 7. Cập nhật nguồn nhóm 4 ngày 17/11/2026, Bản sửa báo nhầm “Chuyển động nhảy khung” (+11 more)

### Community 32 - "use-photo-camera.js"
Cohesion: 0.14
Nodes (17): @mediapipe/tasks-vision@0.10.21, @mediapipe/tasks-vision, getCoverCrop(), cameraError(), usePhotoCamera(), checkPhoto(), detectVisibleFaces(), normalizeDetections() (+9 more)

### Community 33 - "StudentCsvJobs"
Cohesion: 0.13
Nodes (9): CsvPayload, StudentCsvJobs, Accepted, Pending, Result, JobSource, JobView, SubjectInputTest (+1 more)

### Community 34 - "2. Chi tiết Kế hoạch Triển khai 4 Chặng (Đã hiệu chỉnh thực tế)"
Cohesion: 0.15
Nodes (13): 1. Hiện trạng Baseline vs Kiến trúc Đích, 2. Chi tiết Kế hoạch Triển khai 4 Chặng (Đã hiệu chỉnh thực tế), 3. Ánh xạ Thành quả → CV / Portfolio (Chỉ điền số đo thật sau mỗi chặng), CHẶNG AI-1 — Độ chính xác Cốt lõi & Ablation Thực nghiệm (`69%` Impostor Overlap), CHẶNG AI-2 — Bộ Đánh giá Sinh trắc học 2 Track (`ai/eval/`) — Số liệu Thật cho CV, CHẶNG AI-3 — Multi-scale ONNX PAD + Signed Flash-Order Challenge Nonce, CHẶNG AI-4 — Computer Science & ML Systems (`pgvector` HNSW + Concurrency + INT8 Quantization), Danh sách hạng mục kỹ thuật (+5 more)

### Community 35 - "landmark-input.js"
Cohesion: 0.27
Nodes (5): clamp(), EyeCalibration, LANDMARK_MODEL, angleDistance(), LIVENESS_LIMITS

### Community 36 - "icons.js"
Cohesion: 0.08
Nodes (46): ComponentsExample(), Example(), colors, Foundation(), Guide(), items, Showcase(), courses (+38 more)

### Community 37 - "ServerAttendancePage.jsx"
Cohesion: 0.17
Nodes (12): unwrap(), attendanceBody(), useAllServerPages(), AttendanceStep(), record(), verifyBiometric(), methodLabel(), personInitials() (+4 more)

### Community 38 - "openapi-contract.mjs"
Cohesion: 0.19
Nodes (12): audit(), coverage, ajv, dereference(), document, duplicates, operations, responseErrors() (+4 more)

### Community 39 - "Dialog"
Cohesion: 0.23
Nodes (14): Dialog(), ChevronRight, LogOut, MoreHorizontal, animateOverlay(), cancelOverlayMotion(), disclosures, overlays (+6 more)

### Community 40 - "liveness-flow.test.js"
Cohesion: 0.16
Nodes (9): 9. Lượt iPhone đạt trong file hỗ trợ số 3, checkFlashMetrics(), evaluateFlash(), FLASH_LIMITS, FLASH_PROFILE, FLASH_TIMING, FlashSampler, eyeAspectRatio() (+1 more)

### Community 41 - "IriAegis Web — Quy chuẩn giao diện và hướng dẫn cho thành viên"
Cohesion: 0.12
Nodes (17): 1. Mở bộ mẫu, 2. Quyết định thiết kế, 3. Cấu trúc source giao diện, 4. Token dùng chung, 5. Cách dùng component, 6. Camera và trạng thái nghiệp vụ, 7. Responsive, bàn phím và nội dung, 8. Checklist tự kiểm tra trước PR (+9 more)

### Community 42 - "use-liveness-camera.js"
Cohesion: 0.35
Nodes (9): detectionRegion(), lockCamera(), sampleFaceCore(), readLandmarks(), cameraMeasurementContext(), rememberFlashCheck(), useLivenessCamera(), start() (+1 more)

### Community 43 - "BiometricPipeline"
Cohesion: 0.13
Nodes (16): _extract_aligned_192(), _extract_unaligned_192(), run_ablation(), _build_threshold_sweep(), evaluate_pad_manifest(), extract_lfw(), _gather_target_images(), embed_face() (+8 more)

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
Cohesion: 0.15
Nodes (12): 10. Lỗi kết nối Cloudflare sau bước chụp — 17/11/2026, 1. Hiện tượng và số đo, 2. Điều kiện đã biết và phần còn thiếu, 3. Giả thuyết cần kiểm tra, 4. Dữ liệu có thể thu ngay từ Web, 5. Hướng phối hợp nhóm 4, 6. Trạng thái thay đổi frontend, 7. Thu số đo khi giao diện không bật debug — 16/11/2026 (+4 more)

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
Cohesion: 0.22
Nodes (9): 1. Kết luận về trải nghiệm trước khi sửa, 2. Rà soát theo nhóm tác vụ, 3. Hai chế độ dữ liệu, 4. Các API đã có phía frontend, 5. Chạy và thay địa chỉ server, 6. Các điểm nhóm 1 cần chuẩn hóa, 7. Bản đồ code, 8. Kiểm thử và giới hạn xác nhận (+1 more)

### Community 66 - "Thiết kế IriAegis Web"
Cohesion: 0.20
Nodes (9): Bố cục điều hướng, Chuyển động tương tác, Kiểm tra, Màn điểm danh và form, Nguồn quy chuẩn, Nội dung và trạng thái, Thiết kế IriAegis Web, Trình bày camera cho người dùng (+1 more)

### Community 67 - "tunnel"
Cohesion: 0.20
Nodes (10): web, tunnel, command, cpus, depends_on, image, mem_limit, networks (+2 more)

### Community 68 - "IriAegis — Hệ thống điểm danh sinh trắc học khuôn mặt"
Cohesion: 0.20
Nodes (10): 1. Chạy trọn bộ bằng Docker Compose, 2. Chạy phát triển cục bộ (Web + Java + AI), Cấu trúc thư mục & tài liệu, IriAegis — Hệ thống điểm danh sinh trắc học khuôn mặt, Khởi chạy nhanh, Kiến trúc hệ thống, Lệnh kiểm thử, Phạm vi kiểm chứng & giới hạn còn lại (+2 more)

### Community 69 - "DemoControls.jsx"
Cohesion: 0.19
Nodes (14): prepare(), resizePhoto(), templates, exportAttachment(), exportRows(), reportCSV(), recipientRows(), labels (+6 more)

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

### Community 77 - "DemoProvider"
Cohesion: 0.27
Nodes (8): save(), perform(), submit(), save(), DemoProvider(), persist(), write(), DemoPortal()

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

### Community 83 - "Báo cáo Đánh giá Sinh trắc học 2 Track — Chặng AI-2 (IriAegis)"
Cohesion: 0.25
Nodes (7): 1. Phạm vi & Thiết kế Thực nghiệm (Tuân thủ `iriaegis-ai-evaluation`), 2. Track A — Kết quả Xác minh 1:1 (LFW Official 6,000 Pairs), 3. Khóa ngưỡng (Calibration -> Held-Out Test) & Hiệu chuẩn Platt, 4. Track A — Kết quả Nhận diện 1:N Kiosk & Ngưỡng Mở (`N = 10..500`), 5. Track B — Harness ISO/IEC 30107-3 PAD & Kết quả Sanity Cục bộ, Báo cáo Đánh giá Sinh trắc học 2 Track — Chặng AI-2 (IriAegis), Lệnh tái lập toàn bộ benchmark

### Community 84 - "Ponytail"
Cohesion: 0.40
Nodes (4): Before you write, Levels, Ponytail, The smallest complete change

### Community 85 - "numpy"
Cohesion: 0.13
Nodes (16): cosine_similarity(), assess_face_quality(), estimate_head_pose(), measure_blur_and_brightness(), _encode_png(), test_embed_and_verify_reject_blank_or_corrupt_images(), test_embedding_extraction_unit_norm_and_thread_safety(), test_passive_liveness_backward_compatible() (+8 more)

### Community 86 - "Môi trường và đường phát hành"
Cohesion: 0.50
Nodes (4): Khi release lỗi, Môi trường và đường phát hành, Pipeline theo sự kiện, Quan sát và quản trị dữ liệu

### Community 87 - "Attendance"
Cohesion: 0.18
Nodes (4): Attendance, Input, Receipt, WriteResult

### Community 88 - "AbstractApiTest"
Cohesion: 0.14
Nodes (6): AbstractApiTest, AttendanceApiTest, BiometricApiTest, EmailReportApiTest, SubjectApiTest, Checkpoint cho issue đang làm

### Community 89 - "BiometricError"
Cohesion: 0.10
Nodes (10): align_face_112(), extract_5pts_from_mediapipe(), BiometricError, handle_biometric_error(), MiniFASNetV2(), sha256_file(), _Lm, test_align_face_112_recovers_canonical_output_shape_under_rotation() (+2 more)

### Community 90 - ".classSessionKiosk1ToNRotatingQrAndStudentPortalWorkEndToEnd"
Cohesion: 0.33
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
Cohesion: 0.15
Nodes (11): download_all(), _download_with_resume(), main(), resolve_lfw_images_root(), sha256_file(), _l2_normalize(), main(), _download_file() (+3 more)

### Community 107 - "eval_identification.py"
Cohesion: 0.14
Nodes (9): _percentile(), run_benchmark(), calibrate_similarity(), load_calibration_profiles(), main(), _plot_identification(), run_identification_benchmark(), test_calibrate_similarity_handles_legacy_192d_profile() (+1 more)

### Community 108 - "BiometricMathTest.java"
Cohesion: 0.20
Nodes (3): BiometricMathTest, QueryParamsTest, Điểm dừng AI-1 (2026-12-01 — 5-pt Umeyama + FQA + ArcFace 512-D ONNX + Platt Calibration)

### Community 109 - "IriAegis Model Card"
Cohesion: 0.33
Nodes (5): 1. Face Embedding Encoder (Primary): `w600k_mbf.onnx`, 2. Face Embedding Encoder (Legacy Baseline & Rollback): `mobile_face_net.tflite`, 3. Passive Presentation Attack Detection (PAD): `2.7_80x80_MiniFASNetV2.pth`, 4. Face Landmark Detector: `public/models/face-landmarker/face_landmarker.task`, IriAegis Model Card

### Community 110 - "Quy tắc phát triển IriAegis"
Cohesion: 0.50
Nodes (4): Cách làm việc, Giao diện, Quy tắc phát triển IriAegis, Đọc code và kiểm thử theo phạm vi

### Community 111 - "liveness-support.test.js"
Cohesion: 0.36
Nodes (4): copy(), downloadFlashSupport(), flashSupportReport(), history

### Community 114 - "backup-crypto.js"
Cohesion: 0.48
Nodes (6): decode(), decryptBackup(), encode(), encryptBackup(), keyFor(), exportBackup()

### Community 115 - "on"
Cohesion: 0.40
Nodes (5): on, pull_request, push, workflow_dispatch, paths

### Community 116 - "PortalRouter.jsx"
Cohesion: 0.70
Nodes (3): readMode(), PortalRouter(), ServerPortal()

## Knowledge Gaps
- **1 isolated node(s):** `vn.iriaegis:iriaegis-backend`
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 593 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **26 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Khởi động một phiên trên bất kỳ nền tảng nào` connect `eval_pad.py` to `AbstractApiTest`, `BiometricMathTest.java`?**
  _High betweenness centrality (0.434) - this node is a cross-community bridge._
- **What connects `vn.iriaegis:iriaegis-backend` to the rest of the system?**
  _1 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `demo-domain.js` be split into smaller, more focused modules?**
  _Cohesion score 0.1292929292929293 - nodes in this community are weakly interconnected._
- **Why does `Bàn giao giữa người phát triển và coding agent` connect `eval_pad.py` to `handoff.md`?**
  _High betweenness centrality (0.345) - this node is a cross-community bridge._
- **Should `Account` be split into smaller, more focused modules?**
  _Cohesion score 0.10087082728592163 - nodes in this community are weakly interconnected._
- **Why does `Checkpoint cho issue đang làm` connect `AbstractApiTest` to `SecurityConfig.java`, `ReportEmailJobs.java`, `org.junit.jupiter.api.Test`, `eval_pad.py`, `.invalid`?**
  _High betweenness centrality (0.262) - this node is a cross-community bridge._
- **Should `SecurityConfig.java` be split into smaller, more focused modules?**
  _Cohesion score 0.09103840682788052 - nodes in this community are weakly interconnected._