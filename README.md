# IriAegis — Hệ thống điểm danh sinh trắc học khuôn mặt

Ứng dụng full-stack phục vụ quản lý lớp học, sinh viên, điểm danh khuôn mặt chống giả mạo (`1:1`, `Kiosk 1:N`, `QR động 20s`) và báo cáo giảng dạy. Dự án gồm **Web React 19 + Vite**, **Backend Java 25 (Spring Boot 4 + PostgreSQL 17 `pgvector` HNSW + Flyway `V1–V16`)**, **Dịch vụ AI Python (FastAPI + ONNX Runtime + MediaPipe Pool)** và triển khai bằng **Docker Compose**.

## Kiến trúc hệ thống

```mermaid
flowchart LR
  Browser["Web App (React 19 + Vite)<br/>Teacher · Student · Kiosk · QR"] -->|HTTPS / Same-Origin| Edge["Nginx / Vite Proxy"]
  Edge -->|/api/v1/*| Backend["Java 25 · Spring Boot 4<br/>JWT/RBAC · Signed Challenge (V15)"]
  Edge -->|/liveness-api/*| AI["Python · FastAPI AI<br/>FaceLandmarker Pool (4x)"]
  Backend -->|"JdbcClient · Flyway V1–V16<br/>HNSW (<=>) Top-K"| PG[("PostgreSQL 17<br/>pgvector 0.8.7 HNSW")]
  Backend -->|HTTP/1.1 multipart| AI
  AI --> Pipeline["Multi-Scale ONNX PAD (2.7x + 4.0x)<br/>5-pt Umeyama · FQA · ArcFace 512-D"]
```

- **Ranh giới tin cậy:** Backend Java cấp phiên xác thực dùng một lần (90s) và vé thử thách ánh sáng ký **HMAC-SHA256** (`RB`/`BR`, `V15`, bật bắt buộc qua `IRIAEGIS_REQUIRE_LIVENESS_CHALLENGE=true` ở production), gọi dịch vụ AI chạy chống giả mạo đa tỷ lệ (`MiniFASNetV2 2.7x` + `MiniFASNetV1SE 4.0x`, thuần ONNX không phụ thuộc PyTorch) + căn chỉnh 5 điểm Umeyama + lọc chất lượng FQA + trích xuất vector `ArcFace 512-D` (`w600k_mbf.onnx`), truy vấn `pgvector` HNSW và quy đổi xác suất khớp bằng **Platt Calibration**.
- **Hai chế độ Web tách biệt:** Chế độ **Server** (`/#/app`, `/#/student`, `/#/checkin`) kết nối backend thật (không bao giờ fallback sang dữ liệu mẫu khi API lỗi); chế độ **Demo** lưu cục bộ trình duyệt để thử giao diện độc lập.

## Tính năng chính

| Miền | Khả năng đã triển khai |
|---|---|
| **Xác thực & phân quyền** | JWT access/refresh có thu hồi phiên, RBAC `SUPER_ADMIN` / `ADMIN` và token `student_access` tách biệt, giới hạn tốc độ (`AuthRateLimiter`), buộc đổi mật khẩu lần đầu, khôi phục qua SMTP, bootstrap admin gốc (`RootAdminBootstrap`). |
| **Danh mục & ghi danh** | CRUD môn học, hồ sơ sinh viên (xóa mềm), ghi danh theo môn, chuẩn hóa ảnh client-side (`prepare-photo.js`), nhập CSV bất đồng bộ theo dõi qua `GET /api/v1/jobs/{id}`. |
| **Sinh trắc học 1:1, Kiosk 1:N & QR động** | Đăng ký mẫu `arcface-w600k-mbf-512d` kèm điểm chất lượng FQA (`V14`), chống đăng ký trùng mặt và tìm kiếm Kiosk `1:N` bằng chỉ mục **`pgvector` HNSW** (`V16`, `ef_search = 64`, `iterative_scan = relaxed_order`), QR xoay mỗi 20 giây (`QrTotp` HMAC-SHA256) và vé thử thách ánh sáng dùng 1 lần (`V15`). |
| **Phiên buổi học & Cổng Sinh viên** | Mở/đóng phiên điểm danh (`V12`) tự tính `Đúng giờ / Đi muộn`; Cổng Sinh viên (`/#/student`) xem chuyên cần, lịch sử, quét QR 1 chạm (`/#/checkin`) và tự đăng ký khuôn mặt có khóa chống đổi hộ (`face_locked`). |
| **Điểm danh, báo cáo & email** | Điểm danh thủ công idempotent theo UUID, lịch sử phân trang, tổng hợp học kỳ, xuất CSV chống formula-injection, quản lý người nhận và gửi báo cáo CSV qua email. |

## Kết quả đánh giá AI & Hiệu năng hệ thống (Số liệu đo thực nghiệm)

### 1. Độ chính xác sinh trắc học — Track A trên LFW (`6.000` cặp 1:1 & `N=500` Open-Set 1:N)

Chi tiết phương pháp và đủ 5 biểu đồ tại [docs/engineering/eval-report.md](docs/engineering/eval-report.md):

| Cấu hình pipeline | EER (%) ↓ | TAR @ FAR = 1e-3 (%) ↑ | 10-Fold Acc (%) ↑ | Rank-1 (N=500) ↑ | ECE (Hiệu chuẩn) ↓ |
|---|---:|---:|---:|---:|---:|
| Baseline cũ (`MobileFaceNet 192-D` thô, không align) | `19.96%` | `18.09%` | `79.98%` | `28.8%` | `0.1974` |
| `MobileFaceNet 192-D` + 5-pt Umeyama | `0.83%` | `98.23%` | `99.13%` | `98.8%` | — |
| `OpenCV SFace 128-D` (Apache-2.0) + 5-pt Umeyama | `0.57%` | `99.20%` | `99.48%` | `99.3%` | — |
| **IriAegis hiện tại (`ArcFace 512-D` ONNX + Umeyama + Platt)** | **`0.43%`** | **`99.20%`** | **`99.62%`** | **`99.5%`** | **`0.0060`** |

![Đường cong ROC xác minh 1:1 trên 6.000 cặp LFW](docs/engineering/figures/roc_verification_lfw.png)

### 2. Tối ưu hệ thống — `pgvector` HNSW, `FaceLandmarker` Pool, ONNX PAD & INT8 Study

Chi tiết đầy đủ tại [docs/engineering/systems-benchmark.md](docs/engineering/systems-benchmark.md) và [docs/engineering/ai-baseline-report.json](docs/engineering/ai-baseline-report.json):

| Hạng mục tối ưu | Trước nâng cấp | Sau nâng cấp | Mức cải thiện đo được |
|---|---|---|---|
| **Container `iriaegis-ai` (gỡ PyTorch → Multi-Scale ONNX PAD)** | `2.57 GB` | **`1.63 GB`** | **Giảm `-36.6%` (`-0.94 GB`)**, sai số ONNX vs PyTorch `<= 4.17e-7` |
| **Tìm kiếm 1:N `100.000` vector 512-D (`pgvector 0.8.7` HNSW)** | `270.59 ms` (PG Exact P50) | **`9.82 ms`** (`ef=64`, P95 `14.66 ms`) | **Nhanh hơn `27.5×`**; lớp `N=100` đạt **`1.25 ms`**, `Recall@10 = 1.000` |
| **Tải đồng thời 16× luồng (24 ảnh mặt LFW thật, full pipeline)** | `82.81 RPS` / P50 `173.87 ms` (`pool=1`) | **`108.23 RPS`** / P50 **`119.01 ms`** (`pool=4`) | **Throughput `+30.7%`**, **P50 `-31.6%`** (`25.27 ms` đơn luồng) |
| **Thử nghiệm INT8 Static Quantization (QDQ, 6.000 cặp LFW)** | `12.99 MB` / EER `0.4339%` / `9.47 ms` | **`3.36 MB`** / EER **`0.3672%`** / `15.09 ms` | Nén **`3.87×`**, giữ nguyên EER; giữ **FP32** mặc định trên CPU x86 vì phí QDQ quanh DepthwiseConv |

![Biểu đồ hiệu năng pgvector HNSW và tải đồng thời pipeline AI](docs/engineering/figures/systems_benchmark.png)

## Khởi chạy nhanh

### 1. Chạy trọn bộ bằng Docker Compose

Yêu cầu Docker Engine + Compose v2 (chi tiết sao lưu/khôi phục tại [docs/engineering/operations.md](docs/engineering/operations.md)):

```powershell
$env:DATABASE_PASSWORD = '<mật khẩu DB>'
$bytes = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
$env:IRIAEGIS_JWT_KEY = [Convert]::ToBase64String($bytes)
$env:IRIAEGIS_BOOTSTRAP_ADMIN_EMAIL = 'admin@example.test'
$env:IRIAEGIS_BOOTSTRAP_ADMIN_PASSWORD = '<mật khẩu >= 12 ký tự>'
# Tùy chọn production: bắt buộc server flash-order challenge cho mọi request sinh trắc
# $env:IRIAEGIS_REQUIRE_LIVENESS_CHALLENGE = 'true'
docker compose -f infra/compose.yaml up -d --build --wait
```

Truy cập `http://127.0.0.1:8081`.

### 2. Chạy phát triển cục bộ (Web + Java + AI)

- **Frontend (Node 22):** `npm.cmd ci` → `npm.cmd run dev` (mở `http://127.0.0.1:5173`, đặt `API_PROXY_TARGET=http://127.0.0.1:8080` trong `.env.local` để trỏ Java).
- **Backend (Java 25 + PostgreSQL 17 `pgvector`):** xem [backend/README.md](backend/README.md).
- **Dịch vụ AI (Python 3.10):** chạy `python ai/scripts/download_models.py` rồi `uvicorn ai.main:app --host 127.0.0.1 --port 8000` (xem [ai/README.md](ai/README.md)).

## Lệnh kiểm thử

```powershell
npm.cmd run lint               # ESLint
npm.cmd run format:check       # Prettier
npm.cmd run audit:api          # Đối chiếu Web operations với openapi.yml
npm.cmd test                   # 77 unit test (liveness, flash challenge, API client, CSV, contract)
npm.cmd run build              # Build production Vite
npm.cmd run test:ui            # Playwright UI (Chrome)
npm.cmd run test:integration   # Playwright E2E (Chromium + WebKit) với Java + PostgreSQL thật
```

- **Java Backend (`V1–V16` + `pgvector` HNSW):** `.\mvnw.cmd test` trong `backend/` (**30/30** unit & HTTP integration tests).
- **Python AI Service:** `pytest ai/tests -v` (**24/24** tests gồm Umeyama alignment, FQA, calibration, eval metrics/splits, ONNX PAD không phụ thuộc PyTorch, và đa luồng 8-thread `FaceLandmarker` pool).

## Cấu trúc thư mục & tài liệu

| Đường dẫn | Vai trò |
|---|---|
| `frontend/` | Frontend React/Vite (`frontend/src/`: `server/`, `demo/`, `student/`, `liveness/`, `camera/`, `ui/`, `shared/` và `frontend/public/`). Xem [SOURCE-MAP.md](docs/engineering/SOURCE-MAP.md). |
| `backend/` | Spring Boot 4 + Flyway `V1–V16` + `pgvector` + `JdbcClient` chia theo vertical slice (`auth`, `catalog`, `enrollment`, `attendance`, `biometrics`, `email`, `jobs`, `system`, `web`). |
| `ai/` | FastAPI inference (`pipeline.py`, `pad.py`, `alignment.py`, `quality.py`, `calibration.py`), benchmark (`benchmark.py`), lượng tử hóa (`scripts/quantize_arcface_int8.py`), bộ đánh giá (`eval/`), và `tests/`. |
| `infra/` | `compose.yaml`, `compose.dev.yaml`, `nginx.conf`, `web.Dockerfile`, script sao lưu/khôi phục PostgreSQL (`scripts/backup-db.*`, `scripts/restore-db.*`). |
| `docs/decisions/` | ADR ghi lại quyết định kiến trúc (vertical slice JDBC, Postgres jobs/idempotent check-in, pipeline sinh trắc). |
| `docs/engineering/` | **[ai-upgrade-guide.md](docs/engineering/ai-upgrade-guide.md) (Sổ tay giải thích AI-1→AI-4 & từ điển thuật ngữ)**, [ai-engineering.md](docs/engineering/ai-engineering.md), [ai-cs-study-guide.md](docs/engineering/ai-cs-study-guide.md), [eval-report.md](docs/engineering/eval-report.md), [systems-benchmark.md](docs/engineering/systems-benchmark.md), [LIVENESS.md](docs/engineering/LIVENESS.md) và [handoff.md](docs/engineering/handoff.md). |
| `docs/design/` | Quy chuẩn giao diện Android mint/teal ([DESIGN.md](docs/design/DESIGN.md), [DESIGN-TOKENS.md](docs/design/DESIGN-TOKENS.md), [UI-GUIDELINES.md](docs/design/UI-GUIDELINES.md)). |
| `docs/archive/` | Tài liệu bàn giao và đối chiếu lịch sử từ giai đoạn trước. |

## Phạm vi kiểm chứng & giới hạn còn lại

- **Đã kiểm chứng cục bộ & CI:** `77/77` JS unit test, ESLint, Prettier, `audit:api`, `vite build`; `30/30` Java JUnit trên `pgvector/pgvector:0.8.7-pg17` (`V1–V16`); `24/24` AI pytest; trọn bộ Docker Compose (`db`, `ai`, `backend`, `web`, `tunnel`) Healthy + diễn tập `backup-db` / `restore-db`; Playwright `test:integration` (`4/4` Chromium + WebKit); workflow CI tự động cho Frontend ([quality.yml](.github/workflows/quality.yml)), Java ([java-integration.yml](.github/workflows/java-integration.yml)), Python AI ([ai-tests.yml](.github/workflows/ai-tests.yml)), và Docker Compose ([docker-smoke.yml](.github/workflows/docker-smoke.yml)).
- **Giới hạn còn mở:** Chưa thu thập tập mẫu đa chủ thể chứa ảnh in (`print`) và quay lại màn hình (`screen_replay`) để chốt `APCER/ACER` thực địa cho PAD qua `ai/eval/eval_pad.py --manifest`; khóa phơi sáng camera khi nháy đèn trên Safari iPhone phụ thuộc giới hạn trình duyệt và chưa kiểm thử máy chủ SMTP production.
