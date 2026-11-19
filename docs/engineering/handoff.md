# Bàn giao giữa người phát triển và coding agent

## Trạng thái ngày 20/11/2026

- Repo phát triển là `lehuynhhuyhoang05/IrisSample-IriAegis-26T`, remote `origin`, nhánh tích hợp `HuyHoang`. Mốc frontend trước thay đổi nền tảng là `a2e9698`. Roadmap ban đầu ở `9bfacc0`, bản refactor frontend ở `d5c3d67`. Bộ kế hoạch được soạn trên `docs/engineering-plan` kế thừa ba mốc này. Kiểm tra lịch sử thực tế trước khi tạo nhánh mới.
- Web Demo, Web Server theo fixture, camera và client liveness đã có. Baseline refactor ghi nhận 70 unit, 150 Playwright Chromium và 75 WebKit qua. Đây là kết quả của lần refactor. Thử Safari iPhone vật lý và đo tỷ lệ lỗi camera vẫn cần có phiên thử riêng.
- Hạng mục tiếp theo là **F01a** trong [kế hoạch giao sản phẩm](delivery.md). Backend Java, DB của bản cá nhân, pipeline deploy và đánh giá AI độc lập đang ở giai đoạn kế hoạch. Chủ dự án quyết định môi trường phát hành và quyền dữ liệu trước pilot.

## Khởi động một phiên trên bất kỳ nền tảng nào

1. Chạy `git status -sb`, `git remote get-url origin`, `git log -4 --oneline`. Kiểm tra nhánh và thay đổi của người dùng. Khi máy mới chưa có mốc refactor, đối chiếu với chủ dự án về nhánh làm gốc.
2. Đọc [AGENTS.md](../../AGENTS.md), [ROADMAP.md](../../ROADMAP.md) và đúng một epic đang làm. Tra [SOURCE-MAP](../../SOURCE-MAP.md) khi cần tìm caller. Mã và test hiện tại là căn cứ cho hành vi thực tế. Roadmap mô tả đích; một mục được coi là đã giao khi có chứng cứ từ đúng môi trường.
3. Chọn playbook dưới đây theo tác vụ. Agent hỗ trợ Agent Skills có thể nạp `SKILL.md` theo cơ chế nền tảng. Với IDE hoặc model khác, chỉ rõ đường dẫn và yêu cầu đọc bằng Markdown thông thường. Mọi đường dẫn nguồn trong skill tính từ gốc repo. [Định dạng Agent Skills](https://agentskills.io/specification)
4. Trước khi kết phiên, cập nhật checkpoint dưới đây nếu trạng thái hạng mục đã đổi. Lưu kết luận lâu dài trong repo, giữ log đầy đủ ở artifact của lần chạy. Với một issue đang làm dở, ghi bước tái hiện và lệnh tiếp theo để agent kế tiếp bắt đầu ngay.

| Tác vụ | Playbook dùng chung |
|---|---|
| Nối màn hình với Java/PostgreSQL hoặc đổi hợp đồng | [Giao một lát cắt theo API](../../.agents/skills/iriaegis-contract-slice/SKILL.md) |
| Đánh giá chất lượng hoặc độ trễ camera, PAD, đối sánh | [Đánh giá AI](../../.agents/skills/iriaegis-ai-evaluation/SKILL.md) |
| Chuẩn bị release hoặc khôi phục | [Phát hành và kiểm tra phục hồi](../../.agents/skills/iriaegis-release/SKILL.md) |

### Mẫu giao việc cho phiên mới

> Đọc AGENTS.md và docs/engineering/handoff.md. Xử lý F01a theo docs/engineering/delivery.md. Xác định operation, caller, thay đổi nhỏ nhất và test trước khi sửa. Kết thúc bằng commit/nhánh nếu có, lệnh đã chạy, kết quả, thiếu bằng chứng nào và đầu việc tiếp theo.

### Checkpoint cho issue đang làm

| Hạng mục | Trạng thái | Bằng chứng hiện tại | Điểm bắt đầu tiếp theo |
|---|---|---|---|
| F01a | Sẵn sàng bắt đầu | `openapi.yml`, client `src/server/`, fixture `tests/ui/server-contract.spec.js`, chưa có `backend/` | Đối chiếu các request sau login và phiên bản toolchain, rồi tạo skeleton Java + PostgreSQL. |

Khi thay đổi trạng thái, ghi mã issue/PR, nhánh/SHA, file chính, quyết định mới, lệnh test + kết quả + môi trường, blocker và người xử lý. Ghi rõ phép thử chưa chạy. Chỉ nạp lịch sử dài khi một quyết định còn thiếu bằng chứng trong repo.
