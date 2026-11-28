# Kế hoạch giao sản phẩm

**Đích của bản cá nhân 1.0.** Một giảng viên mở lớp được phân công trên iPhone, chọn sinh viên, xác thực và xem bản ghi trong báo cáo. Người vận hành khôi phục được dữ liệu buổi học và truy được phiên bản ứng dụng, model đã dùng. Chủ dự án có thể demo độc lập bằng dữ liệu được phép sử dụng.

**Điểm xuất phát.** Web Demo có dữ liệu cục bộ. Web Server có client và kiểm thử bằng fixture cho 38 operation. Android là mẫu nghiệp vụ. Dịch vụ phân loại ảnh kế thừa chạy riêng. Cách tính điểm danh, phân quyền và xác minh bằng mặt cần được kiểm chứng lại khi chuyển sang Java. Xem [ma trận Android](../archive/DOI-CHIEU-ANDROID-WEB.md), [ma trận API](../archive/DOI-CHIEU-API-SERVER.md) và [bằng chứng liveness](LIVENESS.md).

## Backlog và thứ tự bàn giao

Mỗi mã dưới đây có thể làm epic trong GitHub Issues. Mở issue con theo một kết quả người dùng có thể thử. Sprint dài một tuần, một người giữ một đầu việc triển khai chính. Epic có thể kéo dài nhiều sprint. Thứ tự ưu tiên theo phụ thuộc, thời lượng điều chỉnh sau buổi review đầu tiên.

| Mã | Đầu ra và phạm vi | Cần trước | Nghiệm thu qua entry point |
|---|---|---|---|
| F01 | Java, Maven Wrapper, migration, seed, CI đầu tiên. Phiên đăng nhập và danh sách môn theo giảng viên | Bản FE sau refactor | Từ checkout sạch, đăng nhập bằng hai tài khoản trong Web Server, mỗi tài khoản thấy môn của mình. Khởi động lại Java vẫn đọc được dữ liệu. |
| F02 | Vòng đời tài khoản, Super Admin, hồ sơ, mật khẩu và phục hồi. CRUD môn, lịch, học kỳ, phân công | F01 | Đổi giảng viên rồi kiểm tra quyền đọc/ghi ở cả hai tài khoản. Reset token hết hạn hoặc đã dùng bị từ chối. |
| F03 | Hồ sơ sinh viên, ảnh tham chiếu, ghi danh, tìm kiếm, phân trang, nhập CSV và trạng thái job | F02 | Nhập một lớp mẫu, kiểm tra dòng sai/trùng. Bỏ ghi danh một môn vẫn giữ sinh viên ở môn khác. |
| F04 | Chọn ngày/ca/lớp, ghi nhận thủ công, lịch sử, thống kê, xuất CSV, email báo cáo | F03 | Hai yêu cầu ghi lặp tạo một lần điểm danh. Số trong UI, CSV và DB của cùng buổi khớp. Kiểm thử email bằng hộp thư thử. |
| A01 | Bộ đánh giá phát hiện mặt, liveness, đối sánh 1:1 và thời gian xử lý | Có quyền dùng model/dữ liệu. Làm song song từ sau F01 khi có mẫu | Chạy lại benchmark, xem kết quả theo thiết bị và phân tích một lỗi iPhone. Có baseline trước khi chỉnh. |
| A02 | Đăng ký mẫu có phiên bản, xác minh 1:1, ràng buộc bằng chứng với giao dịch điểm danh | A01, F03–04 | Kết quả đúng người/đúng ca được ghi một lần. Sai người, hết hạn, lỗi AI hoặc dùng lại bằng chứng không sinh lượt mới. |
| R01 | Staging HTTPS, quan sát vận hành, sao lưu, khôi phục và release có thể quay lui | Dựng staging từ F01. Nghiệm thu sau F04/A02 | Chạy demo bằng trình duyệt thật, diễn tập lỗi dịch vụ AI và phục hồi bản sao DB vào môi trường riêng. |
| M01 | Đồng bộ Android standalone/server theo ba operation sync. Room lưu vector 192, profiling bộ nhớ và trích vector trên Android | F03–04, xác nhận quyền và nguồn Android được duy trì | Máy ngoại tuyến ghi nhận, nối mạng và phát lại cùng thay đổi vẫn hội tụ. Đo thời gian trích vector trên thiết bị ghi tên, đối chiếu mục tiêu mentor dưới 50 ms/mặt. |
| P01 | Công bố demo, tài liệu kỹ thuật và phần đóng góp cá nhân | R01, nguồn có quyền công bố | Từ máy sạch chạy lại được demo và một kết quả đánh giá bằng README của bản phát hành. |

**Theo dõi mức tương đương với Android.** Tại mỗi epic, cập nhật một dòng trong ma trận Android cho từng thao tác liên quan, gồm vai trò, màn Web, operation, trạng thái Demo/Java và bài thử. Gán khởi tạo Super Admin, sửa hồ sơ/ảnh Admin cho F02; đăng ký ảnh, kiểm tra trùng cho F03/A02; kiosk mã/mật khẩu, cảnh báo vắng và các biến thể lịch cho F04; backup/restore cho R01. Khi thiếu hợp đồng, mở quyết định trước khi đổi client. Đăng ký tự do cho sinh viên và hỗ trợ mống mắt chờ quyết định sản phẩm, thiết bị và SDK. M01 là hạng mục riêng để theo sát mục tiêu mentor, không chặn phát hành bản Web đầu.

## Sprint đầu có thể giao ngay

**Mục tiêu duy nhất:** đăng nhập từ màn Server hiện tại và đọc đúng danh sách môn từ PostgreSQL. Dự kiến chia ba PR nhỏ.

Điểm nối cụ thể là [ServerHomePage.jsx](../../src/server/catalog/ServerHomePage.jsx). Màn đầu yêu cầu `GET /subjects?limit=5&offset=0` qua client dùng chung. Dùng đúng truy vấn này làm ca nghiệm thu đầu, cùng với phiên đăng nhập và quyền sở hữu môn.

1. **F01a – Khởi động dịch vụ.** Đọc YAML phần health/auth/subjects, liệt kê request FE tự gọi sau đăng nhập. Ghim JDK, Boot và wrapper. Tạo Compose local cho PostgreSQL, migration đầu, tài khoản thử và hai giảng viên có môn riêng. Kiểm tra khởi động từ DB trống và khởi động lại trên cùng volume.
2. **F01b – Phiên và quyền.** Triển khai các operation xác thực của sprint cùng danh sách môn, giữ dạng response mà client đang đọc. Chạy test PostgreSQL thật cho sai mật khẩu, hết phiên, refresh, logout, filter và phạm vi giảng viên. Chốt cách xử lý operation phụ thuộc nếu màn đầu gọi thêm.
3. **F01c – Luồng trình duyệt.** Khởi động Vite với API proxy tới Java, mở Web Server, đăng nhập, xem môn, tải lại, đăng xuất. Dùng test riêng cho backend thật và lưu kết quả kèm SHA. Chạy lại luồng Demo để phát hiện ảnh hưởng ngoài dự kiến.

**Điểm quyết định.** Nếu đặc tả của operation trong sprint mâu thuẫn, ghi hai cách hiểu, caller hiện tại, fixture tái hiện và lựa chọn tương thích. Nếu sprint thiếu thời gian, giữ luồng đăng nhập → đọc môn hoàn chỉnh, chuyển email và quản lý tài khoản sang F02.

## Quy trình solo từ yêu cầu tới nghiệm thu

| Thời điểm | Việc của chủ dự án | Sản phẩm để người khác tiếp quản |
|---|---|---|
| Refinement | Viết người dùng, tình huống, kết quả, phạm vi, ca lỗi, dữ liệu thử và phụ thuộc. Đặt điều kiện nghiệm thu kiểm tra được. | Issue có mã epic, ưu tiên và checklist nghiệm thu. |
| Planning | Chọn một Sprint Goal. Ước lượng theo đầu ra, chia nhỏ nếu một issue đòi đổi nhiều hợp đồng cùng lúc. | Issue được chọn, nhánh ngắn từ lịch sử đã tích hợp trên `HuyHoang`. |
| Phát triển | Tái hiện hành vi, sửa qua entry point thật, test theo ảnh hưởng. Commit theo mục đích như `feat(auth): ...` và `test(auth): ...`. | Diff có thể review, bằng chứng lỗi trước/sau, migration hoặc quyết định thiết kế khi cần. |
| Review và phát hành | Tự đọc diff như reviewer, so quyền, dữ liệu cũ, retry, giao diện iPhone. Chạy pipeline theo [kế hoạch vận hành](operations.md). | PR ghi cách chạy, kết quả, fixture/dịch vụ/thiết bị đã dùng và cách quay lui. |
| Kết sprint | Demo từ thao tác người dùng, đối chiếu tiêu chí, chuyển phần chưa đạt về backlog và chọn một cải tiến quy trình. | Ghi tình trạng ở [bàn giao](handoff.md), liên kết PR/run/release, một việc tiếp theo. |

**Quyết định kiến trúc.** Khi đổi hợp đồng dùng chung, quyền dữ liệu, nền model hoặc cách deploy, ghi ADR ngắn gồm bối cảnh, phương án, quyết định, chi phí, cách kiểm chứng và điều kiện xem lại. Tên đề xuất `docs/decisions/NNNN-ten-quyet-dinh.md`. PR chỉnh UI thông thường chỉ cần ảnh và bài thử của luồng.

**Điểm cộng có thể ưu tiên sau MVP.** (1) Lớp 50 người: đo thời gian từ chọn sinh viên đến bản ghi tiếp theo, thử giữ bộ lọc và vị trí danh sách sau khi quay lại. (2) Mạng chập chờn: cho xem trạng thái của lượt đã gửi bằng mã giao dịch, kiểm thử lỗi mất phản hồi sau khi server ghi. (3) Hỗ trợ camera iPhone: trả lý do thử lại theo bước và đo tỷ lệ hoàn tất trước/sau. Chỉ đưa một cải tiến vào sprint khi đã có baseline và một giả thuyết có thể kiểm tra.
