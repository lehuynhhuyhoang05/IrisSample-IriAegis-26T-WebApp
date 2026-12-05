# Vận hành bằng Docker Compose

Hệ thống gồm 4 dịch vụ chạy trên 2 mạng Docker tách biệt (`app` cho `web` / `backend` / `ai` / `tunnel`; `data` riêng cho `backend` ↔ `db`, chặn `web` và `ai` truy cập trực tiếp PostgreSQL):

- `db` (`postgres:17.9-alpine`, giới hạn 512 MB RAM)
- `ai` (`python:3.10-slim` runtime-only, giới hạn 1.5 GB RAM, `OMP_NUM_THREADS=2`)
- `backend` (`eclipse-temurin:25-jre-alpine`, giới hạn 640 MB RAM, `-XX:MaxRAMPercentage=75.0`)
- `web` (`nginx:1.27-alpine`, giới hạn 128 MB RAM, gzip + cache assets + security headers + reverse proxy `/api/v1` và `/liveness-api/`)

Mọi service đều bật `restart: unless-stopped`, `init: true`, `no-new-privileges:true`, xoay log JSON (`10m × 3` file) và `healthcheck`.

## 1. Cấu hình biến môi trường

Sao chép [infra/.env.example](../infra/.env.example) thành `infra/.env` (đã có trong `.gitignore`) và điền mật khẩu + khóa JWT Base64 32 byte:

```powershell
Copy-Item infra\.env.example infra\.env
$b = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
[Convert]::ToBase64String($b)   # dán giá trị này vào IRIAEGIS_JWT_KEY trong infra/.env
```

## 2. Khởi chạy

**Bản đầy đủ (giống production, cổng `127.0.0.1:8081`):**

```powershell
docker compose -f infra/compose.yaml --env-file infra/.env up -d --build --wait
```

**Chế độ phát triển UI/hot-reload (mở thêm `:8080` Java, `:8000` AI và bật `demo` seed):**

```powershell
docker compose -f infra/compose.yaml -f infra/compose.dev.yaml --env-file infra/.env up -d --build --wait
npm.cmd run dev   # mở http://127.0.0.1:5173 với API_PROXY_TARGET=http://127.0.0.1:8080
```

**Chỉ bật PostgreSQL khi chạy Java/AI trực tiếp trên máy:**

```powershell
docker compose -f infra/compose.yaml --env-file infra/.env up -d --wait db
```

## 3. HTTPS / TLS thật cho camera trên điện thoại (iPhone Safari)

Trình duyệt điện thoại chặn camera trên HTTP trần (`http://<IP>:8081`). Compose có sẵn profile `tunnel` dùng `cloudflared` trỏ vào `web:80` để cấp link `https://*.trycloudflare.com` cùng origin cho cả Web, `/api/v1` và `/liveness-api/`:

```powershell
docker compose -f infra/compose.yaml --env-file infra/.env --profile tunnel up -d
docker compose -f infra/compose.yaml logs tunnel | Select-String 'trycloudflare.com'
```

Khi triển khai lên VPS có domain riêng, đặt Caddy (tự cấp chứng chỉ Let's Encrypt) hoặc Cloudflare Tunnel có token cố định trước `127.0.0.1:8081`.

## 4. Sao lưu và khôi phục PostgreSQL

Windows PowerShell:

```powershell
powershell -ExecutionPolicy Bypass -File infra/scripts/backup-db.ps1
docker compose -f infra/compose.yaml stop backend
powershell -ExecutionPolicy Bypass -File infra/scripts/restore-db.ps1 -File backups/<file>.dump
docker compose -f infra/compose.yaml start backend
```

Linux / macOS / CI (`bash`):

```bash
bash infra/scripts/backup-db.sh backups
docker compose -f infra/compose.yaml stop backend
bash infra/scripts/restore-db.sh backups/<file>.dump
docker compose -f infra/compose.yaml start backend
```

> Cả hai script dùng `pg_dump -Fc -f /tmp/...` + `docker cp` thay vì redirect stdout để tránh hỏng file nhị phân trên Windows PowerShell 5.1.

## 5. Kiểm chứng

- **Trên máy cục bộ (Docker Desktop):** đã build sạch bản Alpine + runtime-only, chạy đủ 4 container `healthy`, kiểm tra xác minh khuôn mặt 1:1 qua Nginx `:8081` (`422 FACE_MISMATCH` và `201 FACE_LIVENESS`) và diễn tập `backup-db.ps1` → xóa môn (`404`) → `restore-db.ps1` khôi phục nguyên vẹn.
- **Tự động trên CI:** workflow [docker-smoke.yml](../.github/workflows/docker-smoke.yml) kiểm chứng lại build 4 container, Nginx proxy và diễn tập `backup-db.sh` / `restore-db.sh` trên `ubuntu-latest`.
