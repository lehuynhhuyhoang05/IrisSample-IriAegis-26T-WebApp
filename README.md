# IriAegis — Hệ thống điểm danh sinh trắc học khuôn mặt

Ứng dụng full-stack phục vụ quản lý lớp học, sinh viên, điểm danh khuôn mặt chống giả mạo 1:1 và báo cáo giảng dạy. Dự án gồm Web React/Vite, Backend Java 25 (Spring Boot 4 + PostgreSQL + Flyway), dịch vụ AI Python (MediaPipe + MiniFASNetV2 + MobileFaceNet 192d) và cấu hình vận hành bằng Docker Compose.

## Kiến trúc hệ thống

```mermaid
flowchart LR
  Browser["Web App (React + Vite)"] -->|HTTPS / Same-Origin| Edge["Nginx / Vite Proxy"]
  Edge -->|/api/v1/*| Backend["Java 25 · Spring Boot 4"]
  Edge -->|/liveness-api/*| AI["Python · FastAPI AI"]
  Backend -->|JdbcClient + Flyway V1-V11| PG[("PostgreSQL 17")]
  Backend -->|HTTP/1.1 multipart| AI
  AI --> Models["FaceLandmarker + MiniFASNetV2 + MobileFaceNet 192d"]
```

- **Ranh giới tin cậy:** chỉ backend Java có quyền mở phiên xác thực dùng một lần (hạn 90 giây), gọi dịch vụ AI để đánh giá chống giả mạo (`MiniFASNetV2`, ngưỡng `0.108`) + so khớp vector 192 chiều (`MobileFaceNet`, `cosine >= 0.75`), và ghi lượt điểm danh trong cùng một transaction PostgreSQL.
- **Hai chế độ Web tách biệt:** chế độ **Server** (`/#/app`) kết nối backend thật (không bao giờ fallback sang dữ liệu mẫu khi API lỗi); chế độ **Demo** lưu cục bộ trình duyệt để thử giao diện độc lập.

## Tính năng chính

| Miền | Khả năng đã triển khai |
|---|---|
| **Xác thực & phân quyền** | JWT access/refresh có thu hồi phiên, RBAC `SUPER_ADMIN` / `ADMIN`, giới hạn tốc độ đăng nhập (`AuthRateLimiter`), buộc đổi mật khẩu lần đầu, khôi phục mật khẩu qua SMTP, bootstrap admin gốc (`RootAdminBootstrap`). |
| **Danh mục & ghi danh** | CRUD môn học, hồ sơ sinh viên (xóa mềm), ghi danh theo môn, nhập CSV bất đồng bộ kèm theo dõi tiến độ (`GET /api/v1/jobs/{id}`). |
| **Sinh trắc học 1:1 & Kiosk 1:N** | Tải ảnh chân dung (ngay khi tạo SV hoặc từ Cổng Sinh viên) tự trích xuất & lưu vector 192d (`student_face_embedding` kèm `face_locked`); hỗ trợ 3 chế độ điểm danh: 1:1 gắn phiên 90s, **Kiosk 1:N** tự nhận diện trong lớp (có biên độ top-1/top-2 chống nhầm), và **QR động xoay mỗi 20 giây** (`QrTotp` HMAC-SHA256) chống gửi ảnh qua chat. |
| **Phiên buổi học & Cổng Sinh viên** | Migration `V12`: mở/đóng phiên điểm danh buổi học (`class_session`) tự tính `Đúng giờ / Đi muộn`; Cổng Sinh viên (`/#/student`, JWT `student_access` tách biệt ở lớp Security) xem chuyên cần từng môn, lịch sử điểm danh, quét QR 1 chạm (`/#/checkin`) và tự đăng ký khuôn mặt có khóa chống đổi hộ. |
| **Điểm danh, báo cáo & email** | Điểm danh thủ công idempotent theo UUID, lịch sử phân trang, tổng hợp học kỳ, xuất CSV chống formula-injection, quản lý người nhận và gửi báo cáo CSV qua email. |

## Số liệu baseline AI (CPU XNNPACK)

Đo trên Windows CPU (`ai/benchmark.py`, lưu tại [ai-baseline-report.json](docs/engineering/ai-baseline-report.json)):

| Bước xử lý | Mô hình | p50 | p95 |
|---|---|---:|---:|
| Phát hiện & căn khung khuôn mặt | MediaPipe `FaceLandmarker` | `1.78 ms` | `2.04 ms` |
| Chống giả mạo (PAD crop 2.7×, ngưỡng `0.108`) | `MiniFASNetV2` (PyTorch CPU) | `12.33 ms` | `13.57 ms` |
| Trích xuất vector 192d L2-normalized (`>= 0.75`) | `MobileFaceNet` (LiteRT XNNPACK) | `4.68 ms` | `5.15 ms` |
| **Toàn luồng gộp (end-to-end)** | `mobilefacenet-192d-v1` | **`18.80 ms`** | **`20.34 ms`** |

## Khởi chạy nhanh

### 1. Chạy trọn bộ bằng Docker Compose

Yêu cầu Docker Engine + Compose v2 (chi tiết sao lưu/khôi phục tại [docs/operations.md](docs/operations.md)):

```powershell
$env:DATABASE_PASSWORD = '<mật khẩu DB>'
$bytes = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
$env:IRIAEGIS_JWT_KEY = [Convert]::ToBase64String($bytes)
$env:IRIAEGIS_BOOTSTRAP_ADMIN_EMAIL = 'admin@example.test'
$env:IRIAEGIS_BOOTSTRAP_ADMIN_PASSWORD = '<mật khẩu >= 12 ký tự>'
docker compose -f infra/compose.yaml up -d --build --wait
```

Truy cập `http://127.0.0.1:8081`.

### 2. Chạy phát triển cục bộ (Web + Java + AI)

- **Frontend (Node 22):** `npm.cmd ci` → `npm.cmd run dev` (mở `http://127.0.0.1:5173`, đặt `API_PROXY_TARGET=http://127.0.0.1:8080` trong `.env.local` để trỏ Java).
- **Backend (Java 25 + PostgreSQL 17):** xem [backend/README.md](backend/README.md).
- **Dịch vụ AI (Python 3.10):** xem [ai/README.md](ai/README.md) (`uvicorn ai.main:app --host 127.0.0.1 --port 8000`).

## Lệnh kiểm thử

```powershell
npm.cmd run lint            # ESLint
npm.cmd run format:check    # Prettier
npm.cmd run audit:api       # Đối chiếu 38 Web operations với openapi.yml
npm.cmd test                # 70 unit test (liveness, API client, CSV, contract)
npm.cmd run build           # Build production Vite
npm.cmd run test:ui         # Playwright UI (Chrome)
npm.cmd run test:integration # Playwright E2E (Chromium + WebKit) với Java + PostgreSQL thật
```

- Java: `.\mvnw.cmd -B verify` trong `backend/` (23 test: 11 unit + 12 HTTP integration trên PostgreSQL).
- Python AI: `pytest ai/tests -q` (6 test bao gồm ảnh mặt thật cùng/khác người và từ chối nhiều khuôn mặt).

## Cấu trúc thư mục & tài liệu

| Đường dẫn | Vai trò |
|---|---|
| `src/` | Frontend React/Vite (`server/`, `demo/`, `liveness/`, `camera/`, `ui/`, `shared/`). Xem [SOURCE-MAP.md](docs/engineering/SOURCE-MAP.md). |
| `backend/` | Spring Boot 4 + Flyway `V1`–`V11` + `JdbcClient` chia theo vertical slice (`auth`, `catalog`, `enrollment`, `attendance`, `biometrics`, `email`, `jobs`, `system`, `web`). |
| `ai/` | FastAPI inference service (`FaceLandmarker` + `MiniFASNetV2` + `MobileFaceNet`), `benchmark.py` và `tests/`. |
| `infra/` | `compose.yaml`, `nginx.conf`, `web.Dockerfile`, script sao lưu/khôi phục PostgreSQL (`scripts/backup-db.*`, `scripts/restore-db.*`). |
| `docs/decisions/` | ADR ghi lại quyết định kiến trúc (vertical slice JDBC, Postgres jobs/idempotent check-in, pipeline sinh trắc 1:1). |
| `docs/engineering/` | Tài liệu kỹ thuật, **[ai-upgrade-guide.md](docs/engineering/ai-upgrade-guide.md) (Sổ tay giải thích AI-1→AI-4 & từ điển thuật ngữ)**, [ai-engineering.md](docs/engineering/ai-engineering.md), [eval-report.md](docs/engineering/eval-report.md), [systems-benchmark.md](docs/engineering/systems-benchmark.md), [LIVENESS.md](docs/engineering/LIVENESS.md) và [handoff.md](docs/engineering/handoff.md). |
| `docs/design/` | Quy chuẩn giao diện Android mint/teal ([DESIGN.md](docs/design/DESIGN.md), [DESIGN-TOKENS.md](docs/design/DESIGN-TOKENS.md), [UI-GUIDELINES.md](docs/design/UI-GUIDELINES.md)). |
| `docs/archive/` | Tài liệu bàn giao và đối chiếu lịch sử từ giai đoạn trước. |

## Phạm vi kiểm chứng & giới hạn còn lại

- **Đã kiểm chứng trên máy cục bộ:** 70/70 JS unit test, ESLint, Prettier, `audit:api`, `vite build`; 23/23 Java test với PostgreSQL 17.5; 6/6 AI pytest; chạy trực tiếp 3 tầng (`PostgreSQL + FastAPI AI + Spring Boot`) và trọn bộ 4 container Docker Compose (`db`, `ai`, `backend`, `web` Nginx `:8081`) cho đăng ký mẫu 192d → từ chối sai người (`422 FACE_MISMATCH`) → chấp nhận đúng người (`201 FACE_LIVENESS`) → chặn dùng lại phiên (`409`); diễn tập thực tế `backup-db.ps1` → xóa môn (`404`) → `restore-db.ps1` khôi phục nguyên vẹn môn, mẫu 192d và check-in; Playwright `test:integration` (4/4 Chromium + WebKit) và UI regression (`liveness` + `server-contract`, 18/18).
- **Tự động hóa trên CI:** workflow [docker-smoke.yml](.github/workflows/docker-smoke.yml) lặp lại quy trình build 4 container, smoke test qua Nginx và diễn tập `backup-db.sh` / `restore-db.sh` trên GitHub Actions `ubuntu-latest`.
- **Chưa kiểm chứng vật lý:** Safari trên thiết bị iPhone thật (WebKit tự động chỉ mô phỏng engine, không thay thế camera/ánh sáng phần cứng) và gửi email qua máy chủ SMTP production.
