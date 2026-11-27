---
name: iriaegis-code-review
description: Rà soát PR/diff IriAegis theo chuẩn Senior Engineer & Ponytail: chống over-engineering, phát hiện lỗi bảo mật/RBAC/transaction, loại bỏ code lặp và mùi AI-generated.
---

1. **Chống over-engineering (Ponytail Ladder):** Kiểm tra xem có thêm dependency, lớp trừu tượng (`Impl`/wrapper 1 hàm), hoặc cấu hình chưa có caller thực tế không. Xóa code thừa trước khi thêm code mới.
2. **Bảo mật & nghiệp vụ Backend (`backend/`):**
   - Mọi endpoint nghiệp vụ gọi `sessions.requireReadyAccount(token)` (không quên chặn `is_first_login = 1`).
   - Kiểm tra RBAC trên cả `ADMIN` (chỉ dữ liệu thuộc `instructor_id`) lẫn `SUPER_ADMIN`, kể cả khi truy cập trực tiếp bằng ID hoặc join liên bảng.
   - Thao tác ghi dùng transaction rõ ràng, khóa `FOR UPDATE`/`FOR SHARE` đúng thứ tự tránh deadlock, lọc `deleted_at IS NULL` ở cả bảng chính và bảng join.
   - Không lộ mật khẩu, hash, token, ảnh thô, stack trace hay thông điệp SQL ra response/log; mọi lỗi trả JSON thống nhất `{"error":{"code","message"}}`.
3. **Độ sạch & tính con người của code:**
   - Controller mỏng (routing + gọi service), không lặp regex/pagination/sort giữa các module, tên class/hàm nhất quán.
   - Frontend (khi sửa): không nén JSX/nhiều `useState` vào 1 dòng dài; tách hàm rõ nghĩa.
   - Không xả thêm file `.md` báo cáo tạm vào thư mục gốc repo.
4. **Bằng chứng kiểm thử:** Phân biệt rõ unit test thuần, HTTP integration test với PostgreSQL thật, E2E trình duyệt nối Java thật và test dùng fixture/mock. Không tuyên bố đạt nếu chưa chạy lệnh xác minh sau lần sửa cuối.
