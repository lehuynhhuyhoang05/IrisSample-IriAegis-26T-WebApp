# Vận hành bằng Docker Compose

Bốn dịch vụ chạy trong cùng một mạng nội bộ: `db` (PostgreSQL 17.9), `ai` (FastAPI + MiniFASNetV2 + MobileFaceNet 192d), `backend` (Spring Boot Java 25), `web` (Nginx phục vụ `dist/` và reverse proxy cùng origin `/api/v1` → `backend:8080`, `/liveness-api/` → `ai:8000/`).

## Khởi chạy toàn hệ thống

```powershell
$env:DATABASE_PASSWORD = '<mật khẩu riêng>'
$env:IRIAEGIS_JWT_KEY = '<chuỗi ngẫu nhiên >= 32 byte>'
# Tùy chọn: tạo admin gốc ở lần chạy đầu (chỉ cần đặt 1 lần)
$env:IRIAEGIS_BOOTSTRAP_ADMIN_EMAIL = 'admin@example.test'
$env:IRIAEGIS_BOOTSTRAP_ADMIN_PASSWORD = '<mật khẩu admin>'
docker compose -f infra/compose.yaml up -d --build --wait
```

Mở `http://127.0.0.1:8081`. `backend` bật `IRIAEGIS_FORWARD_HEADERS=native` để `AuthRateLimiter` thấy IP thật của client qua Nginx (`X-Forwarded-For`). Healthcheck được khai báo cho cả 4 service (`db`, `ai`, `backend`, `web`), nên `--wait` chỉ trả về khi toàn bộ luồng từ Nginx tới Java và AI đã sẵn sàng.

## Sao lưu và khôi phục

Windows PowerShell:

```powershell
pwsh infra/scripts/backup-db.ps1                      # tạo backups/iriaegis-<thời gian>.dump
docker compose -f infra/compose.yaml stop backend
pwsh infra/scripts/restore-db.ps1 -File backups/<file>.dump
docker compose -f infra/compose.yaml start backend
```

Linux / macOS / CI (`bash`):

```bash
bash infra/scripts/backup-db.sh backups
docker compose -f infra/compose.yaml stop backend
bash infra/scripts/restore-db.sh backups/<file>.dump
docker compose -f infra/compose.yaml start backend
```

> Cả hai bản script đều dùng `pg_dump -Fc -f /tmp/...` + `docker cp` thay vì redirect stdout, tránh lỗi hỏng file nhị phân trên Windows PowerShell 5.1.

## Kiểm chứng tự động trên CI

Workflow [docker-smoke.yml](../.github/workflows/docker-smoke.yml) chạy trên GitHub Actions (`ubuntu-latest` có Docker Engine thật):

1. Build và dựng toàn bộ 4 container bằng `docker compose -f infra/compose.yaml up -d --build --wait`.
2. Smoke test qua cổng Nginx `:8081` (`GET /`, `/api/v1/health`, `/liveness-api/health`), đăng nhập root admin và tạo môn `OPS101`.
3. Chạy diễn tập sao lưu/khôi phục thật: `backup-db.sh` → xóa `OPS101` (`404`) → dừng backend → `restore-db.sh` → bật lại backend → xác nhận `OPS101` đã khôi phục.

> Lưu ý trên máy Windows phát triển cục bộ: nếu máy chưa cài WSL2/Docker Desktop thì dùng workflow CI ở trên hoặc chạy trên máy Linux/Docker để kiểm chứng container.
