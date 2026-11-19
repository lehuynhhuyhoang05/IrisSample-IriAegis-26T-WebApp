# IriAegis — Lộ trình phát triển cá nhân

**Mục tiêu sản phẩm.** Giảng viên có thể đăng nhập, quản lý lớp, ghi nhận điểm danh và xem báo cáo. Luồng điểm danh bằng khuôn mặt sẽ có bước kiểm tra liveness và xác minh danh tính. Hệ thống có bản demo triển khai được với dữ liệu giả và hướng dẫn chạy lại.

**Mốc ban đầu.** Repo phát triển là `lehuynhhuyhoang05/IrisSample-IriAegis-26T`. Frontend React/Vite tại commit `a2e9698` trên `HuyHoang` là mốc đối chiếu. Frontend đã có chế độ Demo và phía client cho chế độ Server. Kết quả kiểm thử theo fixture của `openapi.yml` là bằng chứng về FE. Backend Java, tích hợp danh tính đầu cuối và triển khai bản cá nhân là các phần sẽ xây dựng. Xem [đối chiếu API](DOI-CHIEU-API-SERVER.md) và [tích hợp liveness](LIVENESS.md).

## Bộ kế hoạch triển khai

| Khi cần quyết định | Tài liệu chính |
|---|---|
| Làm gì trước, khi nào nghiệm thu và giao cho agent việc gì | [Backlog theo epic, sprint đầu và quy trình solo](docs/engineering/delivery.md) |
| Đặt code ở đâu, module nào sở hữu dữ liệu và hợp đồng nào cần chốt | [Kiến trúc đích và nền code](docs/engineering/architecture.md) |
| AI Engineer thực hiện thí nghiệm nào, đo ra sao và đưa bằng chứng gì vào CV | [Kế hoạch AI và portfolio](docs/engineering/ai-engineering.md) |
| Kiểm thử, phát hành, đo lỗi và phục hồi như thế nào | [CI/CD và vận hành](docs/engineering/operations.md) |
| Tiếp tục từ máy mới, model mới hoặc IDE khác | [Checkpoint, skill và mẫu bàn giao](docs/engineering/handoff.md) |

## Stack đề xuất

| Phần | Lựa chọn | Lý do |
|---|---|---|
| Frontend | React/Vite hiện tại | Tái sử dụng bộ màn nghiệp vụ và client API. Chỉnh khi luồng tích hợp cần đến. |
| Backend | Java 25 LTS, Spring Boot 4, Maven Wrapper | Có hệ sinh thái cho REST, bảo mật và kiểm thử. Chọn bản stable tương thích khi khởi tạo và ghim trong dự án. |
| Dữ liệu | PostgreSQL, Flyway, JdbcClient | Dùng migration có phiên bản, SQL có tham số và giao dịch rõ ràng. Đánh giá JPA khi module mới có nhu cầu. |
| Kiến trúc | Một ứng dụng Java chia package theo nghiệp vụ | Dễ chạy và triển khai một mình. Tách tài khoản, lớp, điểm danh và báo cáo theo trách nhiệm. |
| AI | Liveness hiện có làm mốc, tích hợp qua một giao diện dịch vụ | Dùng lại luồng phù hợp sau khi xác nhận quyền sử dụng model. Đo chất lượng theo thiết bị trước khi đổi pipeline hoặc model. |
| Kiểm thử và vận hành | JUnit, Testcontainers, Playwright, Docker Compose, GitHub Actions | Kiểm thử API với PostgreSQL, chạy lại luồng Web và triển khai lặp được. Chọn môi trường staging sau khi có luồng hoạt động. |

Java 25 thuộc nhóm phát hành LTS, và tài liệu Spring Boot 4 xác nhận hỗ trợ Java 25. Máy phát triển hiện trỏ `java` qua PATH đến JDK 8. Dùng JDK riêng cho backend để các dự án Android cũ tiếp tục dùng cấu hình của chúng. [Oracle Java SE Support Roadmap](https://www.oracle.com/java/technologies/java-se-support-roadmap.html) · [Spring Boot System Requirements](https://docs.spring.io/spring-boot/system-requirements.html)

Redis, message broker, Kubernetes và huấn luyện model được xem xét khi backlog có bài toán cụ thể hoặc số đo cho thấy cần chúng.

## Quy trình Agile cho một người

Làm theo sprint một tuần, mượn Product Backlog, Sprint Goal, review và retrospective từ Scrum. Mỗi tuần chọn một kết quả có thể demo. Cuối tuần tự review kết quả và chọn một điều chỉnh cho sprint sau. [Scrum Guide](https://scrumguides.org/scrum-guide.html)

1. Mỗi hạng mục có mục tiêu người dùng, phạm vi và tiêu chí nghiệm thu. Backlog trong file này là điểm bắt đầu, có thể chuyển sang GitHub Issues khi cần theo dõi trên repo.
2. Mở nhánh ngắn từ `HuyHoang`, ví dụ `feat/backend-foundation`. Mỗi PR mô tả luồng thay đổi, bằng chứng kiểm thử và phần còn mở. Tự review diff và chạy kiểm tra phù hợp trước khi merge.
3. Mỗi hạng mục được coi là hoàn thành khi chạy qua entry point thật, xử lý các nhánh lỗi thuộc phạm vi, có kiểm thử phù hợp và có hướng dẫn chạy lại khi cần. PR cho biết phép thử dùng fixture, dịch vụ thật hay thiết bị thật.
4. Khi dùng agent, giao từng hạng mục với tiêu chí nghiệm thu, yêu cầu đọc đúng hợp đồng và file liên quan, rồi review diff, migration, cấu hình và kết quả kiểm thử. Áp dụng skill theo [AGENTS.md](AGENTS.md).

## Backlog theo thứ tự

| Ưu tiên | Hạng mục | Kết quả có thể kiểm tra |
|---|---|---|
| 1 | Nền backend và luồng đầu tiên | Web đăng nhập, đọc môn của người dùng từ PostgreSQL qua API Java. |
| 2 | Sinh viên, môn học và ghi danh | Thêm/sửa/xóa theo quyền, kiểm tra dữ liệu, phân trang và quản lý sinh viên trong môn. |
| 3 | Điểm danh và báo cáo | Ghi nhận thủ công từ UI, kiểm tra quyền và chống trùng ở backend, xem lịch sử và xuất báo cáo bằng dữ liệu thật. |
| 4 | Kiểm tra mặt trong luồng điểm danh | Backend kết hợp kết quả liveness và đối sánh danh tính với lượt điểm danh. Đánh giá tỷ lệ từ chối nhầm, chấp nhận nhầm và độ trễ trên dữ liệu thử được phép, gồm các lượt Safari iPhone thật. |
| 5 | Vận hành và portfolio | CI ổn định, có staging và dữ liệu demo riêng, log và health check, hướng dẫn triển khai/khôi phục, video demo và sơ đồ kiến trúc. |

Các cải tiến đưa vào backlog theo bằng chứng từ vận hành. Ưu tiên độ ổn định camera trên iPhone, thời gian từ chụp tới kết quả, trải nghiệm thử lại và khả năng chẩn đoán khi lỗi. Số liệu baseline được ghi trước khi thay đổi để so sánh được kết quả.

## Sprint đầu — Web đọc dữ liệu từ backend Java

**Sprint Goal.** Từ giao diện Server hiện tại, một giảng viên đăng nhập và nhìn thấy danh sách môn của mình từ PostgreSQL.

- [ ] Khởi tạo dự án trong `backend/` bằng Spring Boot và Maven Wrapper. Cấu hình JDK 25 riêng. Thêm cấu hình local cho PostgreSQL và endpoint health.
- [ ] Đọc request/response và luồng sử dụng của `/health`, `/auth/login`, `/auth/me`, `/auth/refresh`, `/auth/logout` và `/subjects`. Chốt phần hợp đồng của sprint trong PR trước khi nối UI, gồm các request tự phát sinh sau khi đăng nhập.
- [ ] Thêm migration cho tài khoản và môn học, seed hai tài khoản giảng viên với môn riêng trong môi trường demo. Bảo vệ phiên và quyền truy cập bằng Spring Security. Dùng biến môi trường cho thông tin cấu hình nhạy cảm.
- [ ] Kiểm thử đăng nhập đúng/sai, từ chối khi thiếu phiên, làm mới/đăng xuất và phạm vi danh sách môn giữa hai giảng viên. Dùng PostgreSQL trong kiểm thử tích hợp.
- [ ] Nối Web qua proxy `/api/v1` và demo đăng nhập → thấy môn đúng tài khoản → tải lại trang → đăng xuất. Ghi lệnh chạy local và kết quả thử với backend Java.

**Tiêu chí nghiệm thu.** Chạy được từ checkout mới theo hướng dẫn, dữ liệu môn tồn tại sau khi khởi động lại backend, mỗi giảng viên đọc đúng phạm vi và bản Demo Web vẫn chạy được.

## Bằng chứng cho CV

Lưu một bản demo dùng dữ liệu giả, sơ đồ kiến trúc và hai hoặc ba quyết định kỹ thuật có giải thích trade-off. Khi triển khai xong, ghi rõ phần kế thừa và phần mình thiết kế, xây dựng, đo hoặc vận hành. Khi đưa repo, ảnh hoặc model gốc vào portfolio công khai, xác nhận quyền sử dụng với công ty trước.
