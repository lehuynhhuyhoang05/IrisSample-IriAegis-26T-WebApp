---
name: iriaegis-web-ui
description: Thiết kế, chỉnh sửa và kiểm thử giao diện React/Vite của IriAegis (Demo, Server, Camera) theo quy chuẩn Android mint/teal và mobile-first.
---

1. Đọc `docs/design/DESIGN.md`, `docs/design/UI-GUIDELINES.md` và `docs/engineering/SOURCE-MAP.md` trước khi sửa UI. Tách biệt `src/demo/` và `src/server/`; component dùng chung đặt ở `src/ui/`, tiện ích chung ở `src/shared/`.
2. Giữ nhận diện Android mint/teal từ `docs/design/DESIGN-TOKENS.md`, không tự đổi palette, không thêm thư viện UI/icon/font/animation trang trí. Thiết kế từ viewport 390px trước, sau đó kiểm tra 360px, 768px và 1440px; mobile dùng menu bên trái (`PortalShell.jsx`), không thêm tabbar dưới.
3. Mỗi vùng chỉ có một thao tác chính; không fallback sang dữ liệu Demo khi chế độ Server lỗi; không tự suy diễn trạng thái bảo mật/danh tính phía trình duyệt.
4. Kiểm thử theo ảnh hưởng: chạy `npm.cmd run lint`, `npm.cmd test`, `npm.cmd run build` và Playwright cho luồng bị ảnh hưởng (`npx.cmd playwright test <spec>`), chụp màn hình thật và mở ảnh kiểm tra trực quan (không chỉ dựa vào không tràn ngang). Ghi rõ kết quả WebKit mô phỏng khác với Safari iPhone vật lý.
