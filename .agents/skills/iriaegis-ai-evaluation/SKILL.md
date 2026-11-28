---
name: iriaegis-ai-evaluation
description: Đo hoặc cải thiện camera, liveness và xác minh danh tính IriAegis, bao gồm điều tra lỗi Safari iPhone và so sánh model.
---

1. Xác định bước lỗi từ `docs/engineering/LIVENESS.md` và thời điểm xảy ra. Với lỗi proxy/HTTP, kiểm tra đường truyền và phản hồi riêng trước khi diễn giải thành kết quả model.
2. Chọn E0–E4 trong `docs/engineering/ai-engineering.md`. Ghi baseline, thiết bị, số người/phiên, model hash, split và điều kiện sáng. Nếu chỉ có fixture hoặc WebKit mô phỏng, giới hạn kết luận ở hành vi phần mềm.
3. Đổi một yếu tố cho mỗi thí nghiệm có đối chứng. Khóa ngưỡng trên tập hiệu chỉnh rồi mới dùng tập test. Báo cả ca không hoàn tất, số lượng theo thiết bị, tỷ lệ sai và latency p95. Với lỗi vật lý trên iPhone, ghi thiết bị/iOS và kết quả đo thật khi có.
4. Xuất báo cáo tổng hợp, quyết định giữ hoặc bỏ bản thử và cách chạy lại. Ghi rõ phần model kế thừa và phần đóng góp mới. Giữ mẫu sinh trắc ngoài artifact công khai.
