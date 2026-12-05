# ADR 0003: Xác minh danh tính 1:1 gắn phiên điểm danh và baseline MobileFaceNet 192 chiều

- **Ngày:** 2026-11-27
- **Trạng thái:** Đã áp dụng

## Bối cảnh
Trước A02, trình duyệt chạy thử thách chủ động (chớp mắt, quay đầu, flash) và gọi trực tiếp MiniVision để lấy cờ `is_real`, nhưng `POST /attendance` chỉ ghi nhận thủ công mà không đối sánh khuôn mặt hay ràng buộc phiên trên server.

## Quyết định
1. **Baseline model thống nhất (`ai/`):** Kết hợp MediaPipe `FaceLandmarker` (kiểm tra đúng một mặt `>= 48px`), `MiniFASNetV2` (`2.7` crop, `80×80` BGR, ngưỡng `0.108`) và `MobileFaceNet` (`mobile_face_net.tflite`, `112×112` RGB chuẩn hóa `(x - 127.5) / 128.0`, vector chuẩn hóa L2 **192 chiều**, ngưỡng cosine `0.75`). Giữ tương thích không gian vector với ứng dụng Android kế thừa và lưu kèm `model_version` (`mobilefacenet-192d-v1`).
2. **Đăng ký mẫu gắn vòng đời ảnh:** Khi `POST /students/{id}/photo` cập nhật ảnh, backend xóa mẫu cũ trước rồi mới gọi `ai/` trích vector 192 chiều lưu vào `student_face_embedding` (`real[]` của PostgreSQL, không cần thêm extension `pgvector` cho bài toán 1:1). Nếu ảnh mới không có mặt hợp lệ, mẫu cũ vẫn bị xóa để tránh khớp nhầm.
3. **Phiên xác minh một lần phía Java:**
   - `POST /api/v1/attendance/verify-session` kiểm tra quyền giảng viên, ghi danh, mẫu khuôn mặt đã đăng ký và cấp `session_id` có hạn 90 giây.
   - `POST /api/v1/attendance/verify` đánh dấu tiêu thụ `session_id` trong giao dịch độc lập trước khi gọi `ai/` để chặn replay/brute-force kể cả khi xác thực thất bại. Chỉ khi `MiniFASNetV2` đạt `REAL` **và** `cosine >= 0.75` với mẫu của đúng `student_id`, Java mới ghi `checkin_history` (`verification_method = 'FACE_LIVENESS'`).
   - Giữ nhánh ghi nhận thủ công (`verification_method = 'MANUAL'`) có dấu vết riêng cho giảng viên khi thiết bị sinh viên/camera gặp sự cố.
