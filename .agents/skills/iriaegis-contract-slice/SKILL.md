---
name: iriaegis-contract-slice
description: Triển khai một luồng IriAegis từ Web Server tới Java và PostgreSQL hoặc rà soát thay đổi hợp đồng giữa các tầng.
---

1. Tìm endpoint và method trong `openapi.yml`, tra `docs/archive/DOI-CHIEU-API-SERVER.md` nếu liên quan students/attendance. Theo lời gọi từ màn hình tới `src/server/api/` rồi xem test trình duyệt tương ứng. Truy cả request tự phát sinh sau điều hướng hoặc refresh.
2. Ghi vai trò, phạm vi dữ liệu, request, kết quả và ca lỗi mong đợi của issue. Nếu cần đổi contract, trình bày caller bị ảnh hưởng, migration và cách giữ tương thích trước khi cập nhật hai đầu.
3. Triển khai trong module sở hữu nghiệp vụ. Với thao tác ghi, chạy thử gửi lại và trường hợp hai request cùng tác động. Với danh sách theo giảng viên, dùng hai tài khoản có dữ liệu riêng để kiểm tra phạm vi.
4. Chạy test FE theo fixture và test Java với PostgreSQL khi hai tầng đã có. Để xác nhận tích hợp thật, thao tác bằng Web Server với route trỏ Java, không dùng intercept cho request đang kiểm tra. Báo hai loại kết quả riêng. Cập nhật checkpoint theo `docs/engineering/handoff.md`.
