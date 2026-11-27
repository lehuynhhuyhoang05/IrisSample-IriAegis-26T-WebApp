# ADR 0002: Hàng đợi tác vụ nền và điểm danh idempotent trên PostgreSQL

- **Ngày:** 2026-11-27
- **Trạng thái:** Đã áp dụng

## Bối cảnh
Hệ thống có hai tác vụ nền dài hơn một request HTTP thông thường (nhập CSV sinh viên tới 500 dòng và gửi email báo cáo đính kèm CSV qua SMTP) cùng yêu cầu chống ghi trùng lượt điểm danh khi mạng điện thoại chập chờn hoặc gửi đồng thời.

## Phương án cân nhắc
1. Thêm **Redis + Message Broker** (RabbitMQ/Kafka) cho tác vụ nền và khóa phân tán.
2. Dùng trực tiếp **PostgreSQL** làm nguồn sự thật duy nhất: bảng job (`student_csv_job`, `report_email_job`) kèm `FOR UPDATE SKIP LOCKED`, và chỉ mục duy nhất một phần (`UNIQUE INDEX ... WHERE deleted_at IS NULL`) kết hợp `uuid` phía client cho `checkin_history`.

## Quyết định
Chọn **phương án 2**:
- CSV payload đang chờ được mã hóa AES-GCM bằng khóa dẫn xuất từ `IRIAEGIS_JWT_KEY` và xóa ngay khi job kết thúc.
- Email report chụp danh sách người nhận (`recipients_json`) tại thời điểm xác nhận để thay đổi sau đó không làm sai lệch job đã duyệt.
- `POST /attendance` dùng `INSERT ... ON CONFLICT DO NOTHING RETURNING *` theo `uuid` và khóa duy nhất ngày đang hiệu lực; gửi lại cùng `uuid` + cùng dữ liệu trả HTTP `200`, sai dữ liệu hoặc trùng ngày với `uuid` khác trả `409`.

## Chi phí và đánh đổi
- **Được:** giảm thành phần hạ tầng phải vận hành/sao lưu, trạng thái job bền vững qua lần khởi động lại và đồng nhất giao dịch với dữ liệu nghiệp vụ.
- **Đánh đổi:** polling 1 giây không phù hợp lưu lượng hàng nghìn job/phút; giới hạn 1 lượt/SV/môn/ngày cho tới khi bổ sung thực thể ca học (`class_session`).

## Điều kiện xem lại
Đo độ dài hàng đợi và tuổi job ở staging (R01); chỉ thêm broker riêng khi số liệu cho thấy PostgreSQL là nút cổ chai.
