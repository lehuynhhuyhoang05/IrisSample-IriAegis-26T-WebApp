# Vận hành bằng Docker Compose

Bốn dịch vụ: `db` (PostgreSQL), `ai` (FastAPI), `backend` (Spring Boot), `web` (Nginx phục vụ `dist/` và proxy cùng origin `/api/v1`, `/liveness-api`).

```powershell
$env:DATABASE_PASSWORD = '<mật khẩu riêng>'
$env:IRIAEGIS_JWT_KEY = '<chuỗi ngẫu nhiên >= 32 byte>'
# Tùy chọn: tạo admin gốc ở lần chạy đầu
$env:IRIAEGIS_BOOTSTRAP_ADMIN_EMAIL = 'admin@example.test'
$env:IRIAEGIS_BOOTSTRAP_ADMIN_PASSWORD = '<mật khẩu admin>'
docker compose -f infra/compose.yaml up -d --build --wait
```

Mở `http://127.0.0.1:8081`. Backend chạy với `IRIAEGIS_FORWARD_HEADERS=native` để giới hạn tốc độ đăng nhập thấy IP thật của client qua Nginx.

## Sao lưu và khôi phục

```powershell
pwsh infra/scripts/backup-db.ps1                      # tạo backups/iriaegis-<thời gian>.dump
docker compose -f infra/compose.yaml stop backend
pwsh infra/scripts/restore-db.ps1 -File backups/<file>.dump
docker compose -f infra/compose.yaml start backend
```

Hãy diễn tập khôi phục vào DB trống trước khi tin vào bản sao lưu.

> Trạng thái kiểm chứng: các Dockerfile, `compose.yaml` và script chưa được chạy thật vì máy phát triển chưa cài Docker. Kiểm tra bằng smoke test trên máy có Docker trước khi dùng.
