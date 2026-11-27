# ADR 0001: Kiến trúc Vertical Slice với Spring Boot 4 và JdbcClient

- **Ngày:** 2026-11-27
- **Trạng thái:** Đã áp dụng

## Bối cảnh
Backend IriAegis phát triển theo mô hình một kỹ sư phụ trách xuyên tầng (frontend, backend, AI, vận hành). Phần lớn truy vấn nghiệp vụ gắn chặt với phân quyền giảng viên (`instructor_id`), xóa mềm (`deleted_at IS NULL`), khóa bản ghi (`FOR UPDATE` / `FOR SHARE`) và giao dịch idempotent trên PostgreSQL.

## Phương án cân nhắc
1. **Phân tầng truyền thống + JPA/Hibernate:** tách `controller/service/serviceImpl/repository/entity/dto/mapper`, sinh truy vấn qua Hibernate.
2. **Vertical Slice theo nghiệp vụ + Spring `JdbcClient` + Flyway:** chia package theo miền (`auth`, `catalog`, `enrollment`, `attendance`, `email`, `jobs`, `system`, `web`), giữ visibility ở mức package-private, viết SQL có tham số trực tiếp và dùng migration Flyway bất biến.

## Quyết định
Chọn **phương án 2**. Chỉ trừu tượng hóa những thành phần thực sự dùng chung ở `vn.iriaegis.web` (`ApiError`, `PageResult`, `QueryParams`, `RequestIdFilter`) và `vn.iriaegis.jobs` (`JobSource`, `JobView`).

## Chi phí và đánh đổi
- **Được:** không có N+1 query ẩn, nhìn rõ từng câu SQL, khóa row và cô lập giao dịch (`REPEATABLE_READ`); ít boilerplate, ít dependency, dễ review và bảo trì một mình.
- **Đánh đổi:** phải tự viết ánh xạ `ResultSet` và cập nhật SQL khi đổi cột; kiểm thử cần chạy trên PostgreSQL thật (đã xử lý bằng Flyway + integration test).

## Điều kiện xem lại
Cân nhắc tách lớp hoặc dùng JPA/jOOQ chỉ khi một module phát sinh đồ thị quan hệ nhiều tầng mà SQL thuần trở nên khó bảo trì.
