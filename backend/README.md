# Backend IriAegis

Java 25, Spring Boot 4.0 và PostgreSQL 17. Maven Wrapper ghim Maven 3.9.12. Flyway quản lý schema. Lát cắt đầu dùng `JdbcClient` để truy vấn theo giảng viên và quản lý phiên trong PostgreSQL.

## Chạy local

Mở PowerShell ở gốc repo với Java 25 có trong `JAVA_HOME`. Dùng DB cục bộ dành riêng cho dự án. Đặt một mật khẩu DB riêng rồi khởi động PostgreSQL nếu dùng Docker Compose.

```powershell
$env:DATABASE_PASSWORD = Read-Host 'Mật khẩu DB cục bộ'
docker compose -f infra/compose.yaml up -d --wait db
$key = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($key)
$env:IRIAEGIS_JWT_KEY = [Convert]::ToBase64String($key)
$env:IRIAEGIS_DEMO_PASSWORD = Read-Host 'Mật khẩu hai tài khoản thử (12–72 byte UTF-8)'
Push-Location backend
.\mvnw.cmd verify
$env:SPRING_PROFILES_ACTIVE = 'demo'
.\mvnw.cmd spring-boot:run
Pop-Location
```

Có thể dùng PostgreSQL có sẵn bằng `DATABASE_URL` (JDBC) và `DATABASE_USER`. Mặc định Java nghe ở `127.0.0.1:8080` và DB ở `127.0.0.1:5433/iriaegis`. Dùng lại JWT key khi kiểm tra phiên sau khi khởi động lại. Profile `demo` thêm dữ liệu mẫu khi chưa tồn tại. Để kiểm tra từ DB trống, tạo DB thử riêng. Mật khẩu demo của tài khoản đã seed được giữ qua các lần khởi động.

Mở terminal thứ hai tại gốc repo rồi chạy Web.

```powershell
$env:API_PROXY_TARGET = 'http://127.0.0.1:8080'
npm.cmd run dev
```

Mở `/#/app/login` trên URL Vite. Dùng mật khẩu vừa đặt với hai tài khoản sau. Nếu trình duyệt từng lưu URL server cũ, mở **Kết nối server** rồi đặt URL thành địa chỉ Vite kèm `/api/v1`.

| Tài khoản | Môn hiển thị |
|---|---|
| `teacher.one@example.test` hoặc `DEMO-01` | WEB301 |
| `teacher.two@example.test` hoặc `DEMO-02` | DB201 |

Để chạy test trình duyệt qua Java thật, đặt cùng `IRIAEGIS_DEMO_PASSWORD` trong terminal test, khởi động Java rồi chạy `npm.cmd run test:integration`. `JAVA_API_TARGET` cho phép chọn cổng backend khác. Test Java dùng DB riêng được cấu hình bằng biến môi trường và được bật khi có `IRIAEGIS_DEMO_PASSWORD`. CI dùng DB tạm.

## Phần hợp đồng đã nối

- `GET /api/v1/health`, `POST /api/v1/auth/login`, `GET /api/v1/auth/me`, `POST /api/v1/auth/refresh` và `POST /api/v1/auth/logout`.
- `GET /api/v1/subjects` trả `items`, `total`, `limit`, `offset`; có tìm kiếm, lọc và sắp xếp. Tài khoản ADMIN luôn đọc trong phạm vi giảng viên đang đăng nhập.
- JWT access sống tối đa một giờ, refresh tối đa bảy ngày. Cả hai chịu kiểm tra chữ ký, loại token, hạn và phiên trong DB. Refresh nhận token từ body hoặc Bearer header. Logout thu hồi phiên hiện tại. Mật khẩu của tài khoản do Java tạo dùng BCrypt; đồng bộ tài khoản cũ cần quyết định tương thích riêng ở M01.

Xem [checkpoint](../docs/engineering/handoff.md) để biết trạng thái từng sprint.
