---
name: iriaegis-release
description: Chuẩn bị phát hành IriAegis, kiểm tra artifact staging hoặc diễn tập phục hồi ứng dụng, PostgreSQL và model.
---

1. Đối chiếu `docs/engineering/operations.md` với workflow được Git theo dõi, branch, SHA, môi trường và artifact có thực. Thao tác phát hành dùng phạm vi môi trường mà chủ dự án đã giao.
2. Lập manifest ghép SHA frontend/backend, phiên bản migration, digest image và model được dùng. Đọc kết quả test của chính artifact đó. Ghi smoke test nào còn phụ thuộc dịch vụ hoặc thiết bị thật.
3. Với thay đổi schema/model, kiểm tra khả năng chạy bản cũ trên schema mới, khôi phục DB vào môi trường riêng và xác minh tương thích embedding. Dừng nâng phiên bản khi migration, readiness hoặc luồng trọng yếu thất bại.
4. Ghi digest tốt gần nhất, kết quả smoke/restore, giới hạn và bước xử lý tiếp theo vào release hoặc checkpoint. Để trạng thái “kế hoạch” nếu hiện chỉ có tài liệu.
