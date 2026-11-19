# Kế hoạch AI Engineering và bằng chứng cho portfolio

**Bài toán:** trong buổi học, xác minh người có mặt là sinh viên vừa được chọn. Ba quyết định có nhãn đánh giá riêng: có đúng một mặt đủ chất lượng, có bằng chứng người thật, và ảnh có khớp mẫu đăng ký của sinh viên hay không. Chỉ backend có quyền quyết định ghi lượt điểm danh. Phần có sẵn được mô tả trong [luồng liveness](../../LIVENESS.md).

## Từ baseline tới thí nghiệm

| Mốc | Việc AI Engineer thực hiện | Đầu ra review được |
|---|---|---|
| E0 – Đóng gói baseline | Ghi SHA của FE, nguồn MiniVision, checksum weights, input/crop, thiết bị, runtime, kích thước ảnh và cấu hình. Chạy cùng tập trên laptop và Safari iPhone thật. | Manifest + lệnh tái lập + bảng lỗi theo từng bước. Ghi riêng lỗi transport, timeout và lỗi chất lượng ảnh. |
| E1 – Đánh giá liveness | Thu phiên có đồng ý với nhãn người thật hoặc vật trình diễn thử nghiệm. Gắn thiết bị, điều kiện sáng, loại mẫu, lần thử và phiên bản. | Dataset card, số phiên và số người mỗi nhóm, bảng PAD và tỷ lệ phiên hoàn thành. |
| E2 – Xác minh 1:1 | Dùng detector/alignment và encoder được phép sử dụng. ArcFace 512 chiều là ứng viên theo kế hoạch mentor. Đăng ký ở một phiên, đối chiếu ảnh từ phiên khác, kiểm tra đúng chuẩn crop, thứ tự kênh, normalization và cosine. | Bộ cặp cùng/khác người, đường ROC/DET và ngưỡng chọn được giải thích. Lưu model card ghi nguồn weights, giấy phép, giới hạn. |
| E3 – Tối ưu | Profile từng đoạn camera → gửi → inference → trả kết quả. Chọn một giả thuyết như tải model một lần khi service khởi động hoặc thu nhỏ payload trong giới hạn chất lượng. | Benchmark A/B cùng thiết bị/tập dữ liệu, so latency và sai số. Có quyết định giữ hoặc bỏ thay đổi. |
| E4 – Phục vụ và giám sát | Ghi phiên bản pipeline cùng verdict phía dịch vụ, phân biệt thiếu bằng chứng với từ chối danh tính. Theo dõi theo thiết bị, model, tỷ lệ thử lại và lỗi. | Bản release gắn digest, dashboard trên số liệu tổng hợp, diễn tập quay lui và kết quả kiểm thử A02. |

## Giao thức đánh giá dùng cho A01

1. **Lập danh mục.** Dùng mã người tham gia ngẫu nhiên, mã phiên, mã thiết bị và nhãn. Lưu ảnh thô ở kho riêng có hạn lưu, tách thông tin đồng ý khỏi tập phân tích. Git chỉ lưu schema, manifest đã khử định danh phù hợp, checksum và kết quả tổng hợp. Ghi quy trình rút đồng ý/xóa mẫu. Dữ liệu giả dùng để test plumbing. Phép đo sinh trắc cần dữ liệu có nhãn và quyền sử dụng phù hợp.
2. **Chia dữ liệu trước thí nghiệm.** Tách theo người giữa tập phát triển, hiệu chỉnh và test. Giữ mọi frame của cùng lượt trong một tập. Trong mỗi tập, ảnh tham chiếu và ảnh cần xác minh đến từ các phiên khác nhau. Ghi seed, danh sách mã split và cách tạo cặp. Đếm số người và phiên độc lập để tránh hàng nghìn frame của một người tạo cảm giác tập test lớn.
3. **Chốt giả thuyết và ngưỡng trên tập hiệu chỉnh.** Ví dụ, thời gian nhận frame sau flash trên Safari liên quan đến tỷ lệ từ chối nhầm. Thu timestamp lúc trình bày màu, lúc lấy frame mới và thời gian inference. So theo thiết bị/điều kiện sáng, giữ bản chuẩn để đối chiếu. Khóa cấu hình trước khi chạy test độc lập.
4. **Đánh giá từng tầng.** PAD: APCER là tỷ lệ mẫu trình diễn bị chấp nhận trong từng loại đã thử; BPCER là tỷ lệ lượt người thật bị phân loại sai. Đối sánh: FMR là tỷ lệ cặp khác người được chấp nhận; FNMR là tỷ lệ cặp cùng người bị từ chối. Báo FNMR tại FMR mục tiêu đã chọn, kèm số tử/mẫu. Đếm riêng trường hợp không thu được mặt, không hoàn tất hoặc lỗi mạng. Với sản phẩm, báo tỷ lệ thành công trên **tất cả lượt bắt đầu**, thời gian đến kết quả p50/p95, số lần thử lại. [NIST FRTE 1:1](https://pages.nist.gov/frvt/html/frvt11.html)
5. **Đặt điều kiện phát hành trước khi đo.** Chủ dự án ghi ngân sách FMR, thời gian p95 và mức từ chối người thật chấp nhận được theo mục đích demo/pilot. So bản ứng viên với baseline trên cùng split, gồm iPhone thật. Với tập nhỏ, công bố độ bất định (ví dụ bootstrap theo người), trường hợp chưa đủ mẫu và lỗi đáng kể. Giữ baseline nếu cải thiện tốc độ đi kèm lỗi sai danh tính vượt ngân sách.
6. **Tái lập.** Mỗi run ghi ID, Git SHA, checksum model, manifest/split, cấu hình tiền xử lý, ngưỡng, môi trường, số mẫu bỏ qua và lý do. Lưu bảng kết quả dạng CSV/JSON + giải thích ngắn. Có thể dùng MLflow khi đã có nhiều run cần tìm kiếm. Khởi đầu bằng artifact nhỏ trong CI và kho riêng cho dữ liệu hạn chế quyền.

### Chọn việc có giá trị cho CV

| Vai trò muốn chứng minh | Bằng chứng nên có | Câu mô tả chỉ điền sau khi đo |
|---|---|---|
| AI Engineer | Benchmark tái lập và phân tích lỗi iPhone/laptop | “Thiết kế đánh giá PAD trên [N phiên, K thiết bị], xác định [nguyên nhân], thay đổi BPCER từ [A] xuống [B] tại [điều kiện và APCER].” |
| Applied ML / inference | Model card, kiểm thử sai khác preprocessing, profiler và bảng A/B | “Giảm p95 suy luận từ [A] còn [B] ms trên [phần cứng] với [FNMR tại FMR đã chọn].” |
| Full-stack AI | Test một phiên xác minh được dùng một lần và kết quả được ghi đúng buổi học | “Tích hợp suy luận vào giao dịch điểm danh Java/PostgreSQL, kiểm chứng bằng [ca đồng thời, mất mạng, thử lại].” |
| DevOps / MLOps | Release manifest, log triển khai staging và diễn tập rollback | “Triển khai phiên bản ứng dụng–model theo digest, đo thời gian phục hồi [T] bằng diễn tập [tình huống].” |

Chỉ ghi đóng góp cá nhân thực hiện được, ghi nhận model và module kế thừa. Thí nghiệm huấn luyện/fine-tune chỉ đáng làm khi phân tích baseline chỉ ra lỗi có hệ thống và có đủ dữ liệu được phép dùng. Ưu tiên một bộ đánh giá tin cậy và một cải thiện đo được cho bản portfolio đầu.
