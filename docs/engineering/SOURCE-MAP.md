# Bản đồ source frontend

Điểm vào Web là `src/main.jsx`. `AppRouter.jsx` chọn camera, UI kit hoặc khu vực quản lý theo URL. `PortalRouter.jsx` chọn Demo hoặc Server theo cấu hình người dùng.

| Thư mục | Trách nhiệm |
|---|---|
| `src/app/` | Điều hướng và cấu hình chế độ dữ liệu. |
| `src/demo/` | Các màn nghiệp vụ mô phỏng. Kho dữ liệu cục bộ và quy tắc Demo nằm trong `data/`. |
| `src/server/` | Các màn gọi API thật. `api/` có HTTP client, ánh xạ hợp đồng và tải dữ liệu. `auth/` có phiên đăng nhập. Các phần còn lại theo nghiệp vụ như `catalog/`, `attendance/`, `reports/`, `email/` và `jobs/`. |
| `src/camera/` | Điểm vào `CameraCapture.jsx`, luồng chụp ảnh và hình học preview. `use-photo-camera.js` quản lý camera và bộ phát hiện mặt của luồng chụp ảnh. |
| `src/liveness/` | Giao diện `FullLivenessCamera.jsx`, hook quản lý phiên, chuỗi thử thách, đo phản xạ và API MiniVision. |
| `src/ui/`, `src/styles/` | Component dùng chung, khung portal, token và stylesheet nền. |
| `src/shared/` | Tiện ích được dùng ở cả Demo và Server, như đọc/xuất CSV và hook quản lý tác vụ bất đồng bộ. |
| `src/showcase/` | Các màn minh họa component khi phát triển. |
| `tests/unit/`, `tests/ui/` | Test logic Node và test trình duyệt Playwright. |

## Đặt tên và chọn vị trí

- Dùng `PascalCase.jsx` cho file chứa component. Tên file chính theo tên component cùng vai trò, ví dụ `ServerReportsPage.jsx`, `ServerSessionProvider.jsx`, `CsvImportDialog.jsx`.
- Dùng `kebab-case.js` cho module logic và hook. Hook export tên `useCamelCase`, ví dụ `use-server-resource.js` export `useServerResource`. Dùng `kebab-case.css` cho stylesheet.
- Đặt module cạnh nghiệp vụ sở hữu. Khi cả Demo và Server cùng dùng, đặt component vào `ui/` hoặc tiện ích vào `shared/`. Chỉ tạo một module riêng khi có trách nhiệm rõ.
- Dùng đường dẫn import có phần mở rộng cho các module nội bộ. Đặt tên test theo trách nhiệm với hậu tố `.test.js` hoặc `.spec.js`.

## Nối backend Java

Khi triển khai backend trong `backend/`, đối chiếu các operation cần dùng trong `openapi.yml` và cập nhật FE tại `src/server/api/` cùng màn liên quan. Chạy `npm.cmd run audit:api` để kiểm tra ma trận API chỉ tới đúng file đang triển khai. Chế độ Demo tiếp tục cung cấp dữ liệu mẫu để kiểm tra giao diện độc lập.
