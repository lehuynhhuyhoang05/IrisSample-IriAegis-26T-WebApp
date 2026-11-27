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

Để thử tạo tài khoản và phân công môn, đặt `IRIAEGIS_DEMO_ADMIN_PASSWORD` trước lần chạy profile `demo`. Dùng mật khẩu riêng 12–72 byte UTF-8. Đăng nhập `admin@example.test` hoặc `DEMO-ROOT` và đổi mật khẩu ở lần đầu. Tài khoản được giữ trong DB qua lần khởi động lại.

Ngoài profile `demo`, có thể khởi tạo một `SUPER_ADMIN` đầu tiên cho môi trường sạch bằng `IRIAEGIS_BOOTSTRAP_ADMIN_EMAIL` và `IRIAEGIS_BOOTSTRAP_ADMIN_PASSWORD` (12–72 byte UTF-8, tùy chọn `IRIAEGIS_BOOTSTRAP_ADMIN_NAME`). Cơ chế chỉ tạo khi chưa có `SUPER_ADMIN` nào trong DB và bắt buộc đổi mật khẩu ở lần đăng nhập đầu. Mọi request HTTP gắn header tương quan `X-Request-Id`, các route xác thực công khai có giới hạn tần suất theo IP/tài khoản, và lỗi hệ thống ngoài dự kiến trả cấu trúc JSON `INTERNAL_ERROR`.

Để chạy test trình duyệt qua Java thật, đặt cùng `IRIAEGIS_DEMO_PASSWORD` trong terminal test, khởi động Java rồi chạy `npm.cmd run test:integration`. `JAVA_API_TARGET` cho phép chọn cổng backend khác. Test Java dùng DB riêng được cấu hình bằng biến môi trường và được bật khi có `IRIAEGIS_DEMO_PASSWORD`. CI dùng DB tạm.

## Phần hợp đồng đã nối

- `GET /api/v1/health`, `POST /api/v1/auth/login`, `GET /api/v1/auth/me`, `POST /api/v1/auth/refresh` và `POST /api/v1/auth/logout`.
- `GET /api/v1/subjects` trả `items`, `total`, `limit`, `offset`; có tìm kiếm, lọc và sắp xếp. Tài khoản ADMIN luôn đọc trong phạm vi giảng viên đang đăng nhập.
- `POST /subjects` và `GET/PUT/DELETE /subjects/{id}` quản lý môn, ca và học kỳ. ADMIN tạo môn cho chính mình. SUPER_ADMIN có thể đổi người phụ trách. Xóa là xóa mềm.
- Ngày học kỳ nhận `DD/MM/YYYY` theo màn Web hoặc ISO `YYYY-MM-DD`. Java lưu ngày trong kiểu PostgreSQL `date` và trả `DD/MM/YYYY`.
- `POST /auth/register` dành cho SUPER_ADMIN. `GET /admins` và `GET /admins/{id}` áp dụng quyền trên từng tài khoản. Đổi mật khẩu lần đầu mở quyền truy cập nghiệp vụ, đồng thời thu hồi các phiên đã cấp.
- `GET/POST /students`, `GET /students/{id}` và các route ghi danh dưới `/subjects/{id}/students` dùng mô tả quyền và phân trang của định nghĩa Web đầu tiên trong OpenAPI. Khi tạo từ chi tiết môn, hồ sơ và ghi danh được lưu trong cùng giao dịch. Nếu tạo từ danh sách chung mà chưa chọn môn, giảng viên cần ghi danh bằng mã sinh viên trước khi xem lại hồ sơ đó.
- `PUT/DELETE /students/{id}` cập nhật hồ sơ, tăng `seq` và xóa mềm. Giảng viên được ghi hồ sơ khi mọi môn đang dùng hồ sơ đều thuộc quyền của họ. Super Admin quản lý hồ sơ dùng chung hoặc chưa ghi danh. Bỏ ghi danh chỉ thay đổi môn được chọn.
- `GET/POST /students/{id}/photo` kiểm tra quyền qua hồ sơ. Ảnh JPEG/PNG tối đa 5 MB và 20 triệu pixel được kiểm tra và mã hóa lại trước khi lưu trong PostgreSQL. Trả ảnh qua HTTP có xác thực và `Cache-Control: no-store`. Thay ảnh qua upload. `photo_path` là tham chiếu hiển thị, không mở đường dẫn từ máy người dùng. Ảnh tải lên qua Web đã được thử với PNG tổng hợp.
- JWT access sống tối đa một giờ, refresh tối đa bảy ngày. Cả hai chịu kiểm tra chữ ký, loại token, hạn và phiên trong DB. Refresh nhận token từ body hoặc Bearer header. Logout thu hồi phiên hiện tại. Mật khẩu của tài khoản do Java tạo dùng BCrypt; đồng bộ tài khoản cũ cần quyết định tương thích riêng ở M01.

### Email đặt lại mật khẩu

`POST /auth/forgot-password` và `POST /auth/reset-password` dùng mã một lần hết hạn sau 120 giây. Đặt `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT` và `IRIAEGIS_MAIL_FROM` theo SMTP của môi trường. Với SMTP cần xác thực, đặt `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` và cấu hình TLS của nhà cung cấp. Nếu thiếu SMTP hoặc địa chỉ gửi, API yêu cầu mã trả 503. Bài kiểm thử tích hợp kiểm tra email bằng mail sender giả lập, đồng thời dùng HTTP và DB thật để kiểm tra hạn mã, tái sử dụng và thu hồi phiên.

Xem [checkpoint](../docs/engineering/handoff.md) để biết trạng thái từng sprint.

### Nhập CSV sinh viên

`POST /import/csv` nhận file UTF-8 tối đa 1 MB và 500 dòng. Có thể gửi `subject_id` cho cả file hoặc theo từng dòng. Giảng viên cần chọn môn phụ trách cho mỗi dòng, kể cả khi nhập từ danh sách chung. Các dòng hợp lệ được thêm mới. Dòng trùng, sai dữ liệu hoặc sai quyền xuất hiện trong `result.errors` của `GET /jobs/{id}`. Ảnh tham chiếu được tải riêng sau khi tạo hồ sơ.

Job nằm trong PostgreSQL cho tới khi worker xử lý. Payload được mã hóa khi chờ và được xóa khi job kết thúc. Giữ khóa JWT ổn định qua lần khởi động lại để worker giải mã các job đang chờ. API CSV của bản Java hỗ trợ loại `students`; nhập hàng loạt môn và tài khoản tiếp tục nằm trong backlog.

### Điểm danh thủ công và báo cáo

`POST /attendance` lưu lượt có mặt sau khi kiểm tra quyền với môn và ghi danh của sinh viên. Một sinh viên có tối đa một lượt còn hiệu lực theo môn và ngày, phù hợp với bộ chọn ngày và payload Web hiện hành. Gửi lại cùng UUID và dữ liệu trả cùng bản ghi với HTTP 200. UUID đã dùng cho dữ liệu khác hoặc lượt trùng ngày trả 409. Lượt bị xóa mềm cần UUID mới khi ghi lại. Ngày và giờ thiếu được lấy theo múi giờ Việt Nam.

`GET /attendance` đọc một ngày. `GET /checkins` có phạm vi giảng viên, tìm theo sinh viên và lọc khoảng ngày. Web dùng các kết quả này để xuất CSV. `GET /subjects/{id}/attendance-summary` thống kê sinh viên đang ghi danh trên những ngày có lượt còn hiệu lực của sinh viên đang hoạt động trong khoảng đã chọn. Số vắng ở đây là chênh lệch trong tập ngày quan sát được. Lịch nhiều ca và cảnh báo vắng còn cần các hạng mục riêng.

### Người nhận và gửi email báo cáo

`GET/POST /subjects/{id}/email-recipients`, `PUT/DELETE /subjects/{id}/email-recipients/{email_id}` quản lý danh sách người nhận theo phạm vi môn học, chống trùng email không phân biệt hoa thường và hỗ trợ xóa mềm. `POST /subjects/{id}/send-report` nhận khoảng ngày tùy chọn, chụp danh sách người nhận đang chọn (`is_selected = true`), tạo job trong PostgreSQL và trả `202` kèm `job_id`. Worker định kỳ gửi email kèm tệp CSV tổng hợp (UTF-8 BOM, chống formula injection) qua cấu hình SMTP dùng chung (`SPRING_MAIL_*` và `IRIAEGIS_MAIL_FROM`) và báo kết quả qua `GET /api/v1/jobs/{id}`. Thiếu cấu hình SMTP trả `503 MAIL_UNAVAILABLE`.

### Đăng ký vector khuôn mặt và điểm danh sinh trắc 1:1

Khi `POST /students/{id}/photo` lưu ảnh mới, backend xóa mẫu cũ của sinh viên rồi gọi dịch vụ AI (`IRIAEGIS_AI_URL`, mặc định `http://127.0.0.1:8000`) qua `/api/v1/embed` để trích vector chuẩn hóa L2 **192 chiều** (`mobilefacenet-192d-v1`) lưu vào `student_face_embedding`. Khi điểm danh bằng camera, `POST /attendance/verify-session` cấp `session_id` hạn 90 giây; `POST /attendance/verify` tiêu thụ phiên một lần, gọi `/api/v1/verify-liveness-and-embed` kiểm tra đồng thời `MiniFASNetV2` (`REAL`) và độ tương đồng cosine `>= 0.75` với mẫu của đúng sinh viên trước khi ghi `checkin_history` (`verification_method = 'FACE_LIVENESS'`).

### Đăng ký mẫu khuôn mặt và xác minh 1:1 (A01/A02)

Đặt `IRIAEGIS_AI_URL` (mặc định `http://127.0.0.1:8000` trỏ tới dịch vụ `ai/`). Khi `POST /students/{id}/photo` lưu ảnh, backend xóa mẫu cũ của sinh viên rồi gọi `POST /api/v1/embed` của `ai/` để trích xuất vector chuẩn hóa L2 **192 chiều** (`mobilefacenet-192d-v1`) lưu vào `student_face_embedding`. Phản hồi upload báo `face_enrolled: true/false` và hồ sơ sinh viên có `has_face_template`.

Luồng điểm danh sinh trắc dùng hai bước phía server:
- `POST /api/v1/attendance/verify-session`: kiểm tra quyền giảng viên, ghi danh, mẫu khuôn mặt đã đăng ký và cấp `session_id` có hạn 90 giây.
- `POST /api/v1/attendance/verify`: tiêu thụ `session_id` một lần duy nhất, gọi `POST /api/v1/verify-liveness-and-embed` để xác nhận đúng một mặt, `MiniFASNetV2` đạt `REAL` và `cosine >= 0.75` với mẫu của sinh viên trước khi ghi `checkin_history` (`verification_method = 'FACE_LIVENESS'`).
