---
name: iriaegis-java-backend
description: Phát triển, kiểm thử và rà soát module Java 25 / Spring Boot 4 / PostgreSQL / Flyway trong thư mục backend/ của IriAegis.
---

1. Xác định module sở hữu trong `backend/src/main/java/vn/iriaegis/` (`auth`, `catalog`, `enrollment`, `attendance`, `system`, `web`). Đọc `backend/README.md` và migration mới nhất trong `backend/src/main/resources/db/migration/` trước khi sửa schema.
2. Thêm thay đổi schema bằng migration Flyway mới tăng dần (`V<n>__mo_ta.sql`); không sửa migration đã commit. Dùng `JdbcClient` với SQL có tham số, transaction rõ ràng và khóa (`FOR UPDATE` / `FOR SHARE`) khi kiểm tra quyền ghi liên bảng.
3. Kiểm tra bảo mật & nghiệp vụ bắt buộc: mọi endpoint nghiệp vụ gọi `sessions.requireReadyAccount(token)` (chặn `is_first_login = 1`), phân quyền `SUPER_ADMIN` vs `ADMIN` theo `instructor_id`, lọc `deleted_at IS NULL` ở cả bảng chính lẫn bảng join liên quan, kiểm tra idempotency/retry cho thao tác ghi và không trả mật khẩu/hash/token trong DTO.
4. Viết HTTP integration test trong `backend/src/test/java/vn/iriaegis/ServerContractTest.java` phủ cả nhánh quyền hai giảng viên, lỗi 401/403/404/409/422 và dữ liệu đồng thời.
5. Chạy kiểm thử trên JDK 25 + PostgreSQL 17 thật (trên máy phát triển dùng bộ portable ở `../iris-aegis-tools/java-sprint/maven-local.ps1` cùng PostgreSQL cổng 5433; hoặc `docker compose -f infra/compose.yaml up -d --wait db` rồi `backend/mvnw verify`). Cập nhật `docs/engineering/handoff.md` khi hoàn thành lát cắt mới.
