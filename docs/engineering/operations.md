# Kế hoạch kiểm thử, CI/CD và vận hành

Đây là thiết kế pipeline cho repo cá nhân. Các lệnh npm dưới đây đã được khai báo trong repo. Các job Java, AI, đóng gói và deploy được triển khai theo epic tương ứng. Kiểm tra danh sách workflow trong Git và run trên remote trước khi đánh dấu CI hoạt động.

## Môi trường và đường phát hành

| Môi trường | Dữ liệu và dịch vụ | Bằng chứng |
|---|---|---|
| Local | Vite, Demo hoặc API Java/PostgreSQL qua Compose khi F01 hoàn thành. AI được bật riêng khi cần. | README ghi lệnh, seed và cách xóa riêng DB thử. |
| CI cho PR | Fixture hợp đồng, PostgreSQL tạm bằng Testcontainers. AI dùng input thử cố định có quyền phân phối hoặc stub ghi nhãn. | Báo cáo test với SHA, trình duyệt và loại dịch vụ. |
| Staging | HTTPS cùng origin, Web và Java nối DB riêng; khi kiểm thử A02 dùng AI thật và dữ liệu đã đồng ý. | Smoke test, timestamp, release manifest, kết quả Safari iPhone thật. |
| Bản demo phát hành | Dữ liệu minh họa tách biệt, tài khoản và secret riêng, artifact đã qua staging. | Tag, release notes, giới hạn và đường quay lui. |

### Pipeline theo sự kiện

1. **Pull request → kiểm tra thay đổi.** Cài theo lockfile với `npm ci`. Khi chạm FE chạy `npm run lint`, `npm test`, `npm run build`; khi chạm contract chạy `npm run audit:api` và test contract trình duyệt. Chọn test Playwright cho luồng đổi, chạy đủ `npm run test:ui` và `npm run test:webkit` khi đổi shell, phiên hoặc ở mốc release. Trên Windows PowerShell có thể gọi `npm.cmd`.
2. **Khi có backend → thêm job Java.** Chạy wrapper `./mvnw verify` trong `backend/` với JDK đã ghim. Test migration từ DB trống và từ schema release trước, kiểm tra quyền hai giảng viên, gửi lặp và giao dịch đồng thời. Job xuyên tầng khởi động Java, PostgreSQL và Web, dùng Playwright không intercept API nghiệp vụ. Khi đổi contract chạy cả job FE và Java.
3. **Khi có pipeline AI → thêm job nhanh trên PR.** Kiểm tra hình dạng tensor, crop, preprocess, định dạng phản hồi, model hash và xử lý timeout. Benchmark đủ tập trong môi trường riêng có quyền dữ liệu theo lịch hoặc khi đổi model/ngưỡng. Chỉ xuất metric tổng hợp. Kết quả fixture, suy luận thực và iPhone vật lý có nhãn riêng.
4. **Merge vào HuyHoang → đóng gói và đưa lên staging.** Build Web tĩnh và image Java, kèm AI nếu được phép. Ghi SHA, digest image, version migration, hash model và contract vào release manifest. Chạy migration trước khi nhận traffic mới, probe health/readiness và test đăng nhập → danh sách môn → ghi nhận → báo cáo theo phạm vi đã giao. Nếu fail, dừng nâng phiên bản.
5. **Tag release → phát hành.** Dùng chính digest đã qua staging, xác nhận kết quả smoke, migration và quyền phân phối. Cấu hình GitHub Environment cho secret deploy riêng. Tách quyền đọc code của PR khỏi quyền phát hành, ghim action bên thứ ba tới commit và giới hạn quyền từng job. [GitHub Actions secure use](https://docs.github.com/en/actions/reference/security/secure-use)

### Khi release lỗi

- Trước migration làm thay đổi dữ liệu, sao lưu DB và thử phục hồi bản sao vào DB tách biệt. Ưu tiên thêm cấu trúc tương thích, chuyển đọc/ghi, rồi mới bỏ cột ở release sau. Migration đã phát hành được sửa bằng migration tiếp theo.
- Nếu chỉ lỗi ứng dụng hoặc model, chuyển về digest tốt gần nhất tương thích với schema, kiểm tra readiness, đăng nhập và đọc báo cáo. Nếu đã biến đổi dữ liệu, dừng ghi bị ảnh hưởng, đánh giá forward-fix hoặc restore vào DB riêng, đối soát các lượt sau thời điểm backup trước khi chuyển. Ghi thời gian phục hồi và mất dữ liệu thực tế.
- Khi dịch vụ AI hoặc tunnel lỗi, trả trạng thái có thể thử lại, giữ ngữ cảnh buổi học, đối chiếu correlation ID giữa reverse proxy, Java và AI. Kiểm tra một lượt chỉ được ghi sau khi backend xác nhận thành công.

### Quan sát và quản trị dữ liệu

Theo dõi tỷ lệ lỗi API theo route, p95 login/check-in, số lượt ghi trùng bị chặn, hàng đợi CSV/email, latency/tỷ lệ lỗi từng bước liveness và xác minh. Phân biệt lỗi kết nối với verdict của model. Log cấu trúc gồm request ID, mã lỗi, thời lượng và phiên bản. Giữ ảnh, embedding, mật khẩu, token và mã sinh viên ngoài log/trace công khai. Quy định người truy cập, thời hạn lưu và lịch xóa cho dữ liệu thử trước pilot.

Đặt mục tiêu độ trễ, RPO (khoảng dữ liệu có thể mất) và RTO (thời gian cần để phục hồi) sau khi đo staging và biết ngân sách. Mỗi release ghi một bảng gồm giá trị mục tiêu, số đo, môi trường, người kiểm tra và quyết định phát hành. Thử hoàn nguyên một phiên bản và khôi phục DB là tiêu chí nghiệm thu của R01.
