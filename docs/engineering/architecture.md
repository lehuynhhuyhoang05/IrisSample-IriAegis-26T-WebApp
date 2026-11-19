# Kiến trúc đích và nền code

**Quyết định đề xuất cho bản cá nhân.** Giữ Web ở thư mục gốc để các lệnh phát triển, build và test hiện tại tiếp tục dùng được. Backend là một ứng dụng Java chia module theo nghiệp vụ. AI có vòng đời model và môi trường suy luận riêng. PostgreSQL giữ bản ghi điểm danh chính thức. Cấu trúc nguồn hiện hữu nằm trong [SOURCE-MAP](../../SOURCE-MAP.md).

```mermaid
flowchart LR
  Browser[Web Server trên trình duyệt] -->|HTTPS| Edge[Reverse proxy]
  Edge -->|/api/v1| Java[Spring Boot]
  Java --> PG[(PostgreSQL)]
  Java -->|xác minh theo phiên| AI[Dịch vụ suy luận]
  AI --> Models[Model có phiên bản]
  Java --> Store[Kho ảnh riêng khi cần lưu]
  Java --> Job[Job nhập CSV và gửi email]
  Demo[Web Demo] --> Local[Dữ liệu demo trong trình duyệt]
```

Sơ đồ mô tả đích triển khai. Bản Web hiện tại gọi MiniVision qua proxy riêng. Việc chuyển quyền ra quyết định sang Java thuộc A02. Web tiếp tục phụ trách quyền camera, hướng dẫn thao tác và phản hồi ngay khi khung hình chưa phù hợp.

| Vị trí | Trạng thái | Trách nhiệm và quy ước |
|---|---|---|
| `src/`, `tests/`, `openapi.yml` | Có trong repo | React/Vite, Demo và Server tách biệt. `src/server/` chứa client phía trình duyệt. Test bằng fixture kiểm tra FE. |
| `backend/` | F01 đã triển khai | Java 25, Spring Boot 4, Maven Wrapper, Spring Security, JdbcClient và Flyway. Package gốc `vn.iriaegis`. Các module đang có là auth, catalog và system. |
| `ai/` | Dự kiến A01 | Bộ đánh giá, manifest dữ liệu, cấu hình preprocessing và phiên bản model. Chỉ đưa runtime/model kế thừa vào repo sau khi rõ quyền sử dụng. |
| `infra/` | Dự kiến F01/R01 | Compose, reverse proxy, cấu hình môi trường mẫu, hướng dẫn release/restore. Secret đi qua môi trường hoặc secret store. |
| `.github/workflows/` | Quy trình đề xuất | Kiểm tra trên PR và triển khai artifact theo SHA. Xác nhận các workflow được track trước khi cấu hình required checks. |

Java 25 nằm trong dải tương thích Spring Boot 4. Khi bootstrap, ghim bản vá stable và wrapper trong repo. Dùng toolchain riêng để dự án Android cũ vẫn chạy với JDK của nó. [Spring Boot System Requirements](https://docs.spring.io/spring-boot/system-requirements.html)

F01 dùng JdbcClient để giữ trực tiếp các điều kiện lọc giảng viên, transaction cấp phiên và truy vấn phân trang trong SQL. Xem xét JPA khi module mới cần quản lý quan hệ phức tạp.

### Biên module và dữ liệu

- HTTP controller làm validation cấu trúc và ánh xạ DTO. Service kiểm tra quyền theo đối tượng, điều phối nghiệp vụ và mở transaction. Repository truy cập dữ liệu của module. DTO bám schema public, entity giữ cấu trúc nội bộ. Hàm dùng chung chỉ tách khi có caller thực sự.
- Auth quản lý tài khoản, vai trò và phiên. Catalog quản lý môn, giảng viên, ca học và học kỳ. Enrollment quản lý hồ sơ sinh viên và quan hệ sinh viên–môn. Attendance sở hữu lượt ghi nhận, loại ghi nhận và tham chiếu phiên xác minh. Reporting đọc dữ liệu trong phạm vi giảng viên. Job lưu trạng thái, số dòng thành công/lỗi và kết quả gửi email.
- Mô hình quan hệ đích gồm tài khoản → môn phụ trách, sinh viên ↔ môn qua ghi danh, môn → buổi học, buổi học + sinh viên → lượt điểm danh. Chốt khóa buổi học và múi giờ nghiệp vụ qua ADR trước migration điểm danh. Dùng unique constraint cho ghi danh và lượt theo khóa nghiệp vụ đã chốt. UUID của request giúp retry khi mất phản hồi. Test hai request đồng thời.
- Ảnh đăng ký và embedding có vòng đời, người được truy cập và thời hạn lưu riêng. Embedding lưu kèm phiên bản model, preprocessing và số chiều. Java chỉ so sánh mẫu cùng không gian vector. Khi đổi model cần tái tạo mẫu có quyền dùng hoặc đăng ký lại. Đối sánh 1:1 chỉ cần đọc mẫu của sinh viên đã chọn. Chỉ thêm pgvector/index tìm gần nhất ở bài toán tìm trùng 1:N có số đo.
- Nhập CSV và gửi email cần trạng thái bền vững qua lần khởi động lại. Bắt đầu bằng bảng jobs cùng worker có giới hạn đồng thời. Khi có backlog lớn, đo độ dài hàng đợi và tuổi job trước quyết định dùng Redis. Đặt khóa chống lặp cho tác vụ có tác dụng phụ.

### Hợp đồng và ranh giới tin cậy

Bản gốc khai báo lặp hai path `/students` và `/attendance`. Parser có thể báo lỗi hoặc mất một định nghĩa. Dùng [đối chiếu API](../../DOI-CHIEU-API-SERVER.md), caller và test để chốt từng method/payload trong PR hợp đồng trước khi sinh SDK hoặc stub. Giữ bản gốc truy nguyên được. Khi mở API mới, mô tả quyền, request, response, lỗi, phân trang, tương thích và ca kiểm thử. Ba route sync dành cho Android thuộc M01.

Trong luồng sinh trắc dự kiến, Java cấp phiên gắn sinh viên, môn/buổi, người thao tác và hạn dùng. Dịch vụ tin cậy xử lý bằng chứng cùng phiên và trả quyết định về server. Server xác minh nguồn và ràng buộc của kết quả trước khi ghi. Tín hiệu chớp mắt/quay đầu/flash tự báo từ browser chỉ có giá trị hỗ trợ nếu server chưa xác minh được challenge. Phiên hết hạn, kết quả lỗi hoặc sai ngữ cảnh trả trạng thái thử lại. Trong một transaction, tiêu thụ bằng chứng một lần và tạo lượt điểm danh. Ghi nhận thủ công có quyền và dấu vết riêng.

### Những quyết định cần chốt đúng lúc

| Trước khi | Vấn đề | Căn cứ ra quyết định |
|---|---|---|
| F01b | Dạng phiên, vòng đời access/refresh và logout | Contract hiện tại, cách FE lưu/gửi phiên, bài thử thu hồi và quyền hai giảng viên. |
| F04 | Múi giờ, ca trùng, muộn/vắng và việc sửa điểm danh | Đối chiếu Android, fixture ở ranh giới thời gian, audit ai sửa và lý do. |
| A01/A02 | Quyền dùng weights/dữ liệu, lưu ảnh bao lâu, khi nào phải đăng ký lại | Nguồn model, đồng ý của người thử, khả năng xóa mẫu, khả năng quay lui. |
| R01 | Nơi chạy staging, chi phí, lưu backup, ai được mở demo | Ngân sách cá nhân, đo tải thực tế, yêu cầu HTTPS cho camera và khả năng phục hồi. |
