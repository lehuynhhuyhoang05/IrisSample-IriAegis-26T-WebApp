# Quy tắc phát triển IriAegis

`origin` chính thức là `lehuynhhuyhoang05/IrisSample-IriAegis-26T-WebApp`. Remote `original` trỏ về repo cũ (`thang-nghien-dua/IrisSample-IriAegis-26T`) và được giữ để tham chiếu khi chủ dự án yêu cầu. Repo này phát triển theo phạm vi full-stack, AI và vận hành. Xem [lộ trình và backlog](ROADMAP.md) trước khi mở hạng mục mới.

## Cách làm việc

Khi tiếp nhận repo hoặc đổi coding agent, bắt đầu ở [checkpoint và playbook](docs/engineering/handoff.md) và đồ thị tri thức **Graphify** tại `graphify-out/`:
- Đọc [graphify-out/wiki/index.md](graphify-out/wiki/index.md) hoặc [graphify-out/GRAPH_REPORT.md](graphify-out/GRAPH_REPORT.md) trước khi grep/đọc thô nhiều file (hoặc dùng `graphify query` / `graphify explain` / `graphify path` nếu có CLI).
- Sau khi sửa mã nguồn, cập nhật đồ thị cục bộ không tốn token LLM bằng `graphify update . && graphify export wiki`.
- Kế hoạch nâng cấp AI & CS nằm tại [docs/engineering/ai-engineering.md](docs/engineering/ai-engineering.md) và lý thuyết nền tảng tại [docs/engineering/ai-cs-study-guide.md](docs/engineering/ai-cs-study-guide.md).

Các skill trong `.agents/skills/` dùng được dưới dạng Markdown trên mọi nền tảng. Quyết định và bằng chứng nằm trong Git để người tiếp quản đọc được từ checkout mới.

- `HuyHoang` là nhánh tích hợp hiện tại. Mở nhánh ngắn cho từng hạng mục. Mỗi hạng mục có kết quả quan sát được, tiêu chí nghiệm thu và bằng chứng kiểm thử để review qua PR.
- Bắt đầu từ một luồng người dùng chạy xuyên qua giao diện, API và dữ liệu. Khi đổi API, đối chiếu nơi gọi trong frontend và ghi rõ phần tương thích hoặc quyết định thay đổi hợp đồng. Xem [bản đồ source và quy ước đặt tên](docs/engineering/SOURCE-MAP.md).
- Ghi rõ phần kế thừa và phần tự xây khi cập nhật tài liệu. Đối chiếu quyền sử dụng trước khi phát hành source, ảnh hoặc model của công ty. Dùng dữ liệu giả cho demo, test và tài liệu portfolio.
- Dùng skill theo phạm vi trong `.agents/skills/`: `ponytail` để chống over-engineering trước khi viết code mới, `iriaegis-code-review` để rà soát PR/diff theo chuẩn senior, `iriaegis-web-ui` cho giao diện/mobile/camera Web, `iriaegis-java-backend` cho Spring Boot/Flyway/PostgreSQL, `iriaegis-contract-slice` cho lát cắt xuyên tầng FE–BE, `iriaegis-ai-evaluation` cho đánh giá liveness/AI, và `iriaegis-release` cho phát hành/phục hồi.

## Giao diện

Đọc `docs/design/DESIGN.md` và `docs/design/UI-GUIDELINES.md` trước khi sửa UI. Giao diện nghiệp vụ dùng `src/ui/PortalShell.jsx`; thư viện mẫu dùng `src/ui/AppShell.jsx`.

- Thiết kế từ viewport 390px trước, sau đó 360, 768 và 1440px. Không chuyển nguyên sidebar desktop thành một khối nhiều hàng phía trên mobile.
- Dùng token và component hiện có. Mỗi vùng chỉ có một thao tác chính, bỏ mọi câu chữ/thành phần không giúp thực hiện tác vụ.
- Không thêm thư viện UI, font, icon hoặc animation mới chỉ để trang trí.
- Sau khi sửa, dùng Playwright chụp màn thật, mở ảnh và sửa vấn đề nhìn thấy. Test không tràn ngang chưa đủ để kết luận giao diện tốt.
- Ghi đúng môi trường đã kiểm thử. WebKit tự động không tương đương Safari iPhone thật.
- Ghi cải thiện ngoài nghiệp vụ Android là đề xuất; không tự thêm nghiệp vụ hoặc quy tắc backend.

- Nhận diện bắt buộc theo Android mint/teal; không tự thay palette. Mobile dùng menu bên trái theo ảnh trưởng nhóm cung cấp, không thêm tabbar dưới. Báo cáo dùng nhãn/số gọn, không vẽ bar màu cho ba tổng trạng thái.

## Đọc code và kiểm thử theo phạm vi

- Tìm bằng `rg -n`/`rg --files`, đọc vùng code cần sửa. Không đọc lại toàn bộ source, lịch sử hội thoại hoặc tất cả tài liệu để xử lý một việc nhỏ; bỏ qua `node_modules`, `dist`, log và trace khi tìm source.
- Demo dùng `src/demo/`. Chế độ Server dùng `src/server/`. Camera và liveness nằm ở `src/camera/` và `src/liveness/`. Đọc operation liên quan trong `openapi.yml` và tra xung đột lịch sử tại `docs/archive/DOI-CHIEU-API-SERVER.md`.
- Kiểm thử theo ảnh hưởng: tài liệu không đổi hành vi thì chỉ kiểm tra nội dung/diff; logic chạy test liên quan; UI chạy Playwright cho luồng và viewport bị ảnh hưởng, mở screenshot. Chạy toàn bộ Chrome/WebKit ở mốc bàn giao, khi người dùng yêu cầu kiểm tra tổng thể hoặc khi thay đổi dùng chung có phạm vi rộng.
- Với lần chạy dài, lưu log ra thư mục công cụ ngoài repo, chỉ trả kết quả tổng hợp; khi thất bại đọc đúng lỗi và trace liên quan. Không lặp lại bộ test đã đạt nếu chưa có thay đổi hay nghi vấn mới.
- Báo cáo ngắn: kết quả, phần thay đổi, kiểm tra và giới hạn còn lại. Phân biệt fixture với API thật, WebKit với iPhone thật. Không in lại nguyên file/spec/log trong trao đổi.
