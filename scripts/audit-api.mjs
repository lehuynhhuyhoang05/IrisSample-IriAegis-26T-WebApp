/* global process, console, URL */
import fs from 'node:fs'
import { operations, duplicates } from './openapi-contract.mjs'

// Every Web operation must have an explicit UI/controller location, including planned routes.
export const coverage = {
  'GET /health': ['auth/ServerAuthPage.jsx', 'Kết nối → Kiểm tra kết nối'],
  'POST /auth/login': ['auth/ServerSessionProvider.jsx', 'Đăng nhập bằng email hoặc mã'],
  'POST /auth/refresh': ['api/api-client.js', 'Tự làm mới token sau 401'],
  'GET /auth/me': ['auth/ServerSessionProvider.jsx', 'Khôi phục phiên'],
  'POST /auth/logout': ['auth/ServerSessionProvider.jsx', 'Đăng xuất'],
  'POST /auth/forgot-password': ['auth/ServerAuthPage.jsx', 'Yêu cầu mã qua email'],
  'POST /auth/reset-password': ['auth/ServerAuthPage.jsx', 'Đặt lại mật khẩu'],
  'POST /auth/change-password': ['auth/ServerProfilePage.jsx', 'Hồ sơ / lần đăng nhập đầu'],
  'POST /auth/register': ['catalog/ServerEntityForm.jsx', 'Super Admin → tạo tài khoản, chọn vai trò'],
  'GET /students': ['catalog/ServerCatalogPage.jsx', 'Danh sách, tìm kiếm, sắp xếp, phân trang'],
  'POST /students': ['catalog/ServerEntityForm.jsx', 'Thêm sinh viên, có thể ghi danh ngay'],
  'GET /students/{id}': ['catalog/ServerDetailPage.jsx', 'Chi tiết sinh viên'],
  'PUT /students/{id}': ['catalog/ServerEntityForm.jsx', 'Sửa sinh viên; ảnh qua endpoint ảnh'],
  'DELETE /students/{id}': ['catalog/ServerCatalogPage.jsx', 'Xóa mềm hồ sơ'],
  'GET /students/{student_id}/photo': ['catalog/StudentPhotoDialog.jsx', 'Tải ảnh qua Bearer token'],
  'POST /students/{student_id}/photo': ['catalog/StudentPhotoDialog.jsx', 'Chụp/chọn và upload JPEG/PNG'],
  'GET /subjects': ['catalog/ServerCatalogPage.jsx', 'Tìm, lọc status/instructor_id, sắp xếp, phân trang'],
  'POST /subjects': ['catalog/ServerEntityForm.jsx', 'Tạo môn có trạng thái và thông tin học kỳ'],
  'GET /subjects/{subject_id}': ['catalog/ServerDetailPage.jsx', 'Chi tiết môn'],
  'PUT /subjects/{subject_id}': ['catalog/ServerEntityForm.jsx', 'Sửa môn'],
  'DELETE /subjects/{subject_id}': ['catalog/ServerCatalogPage.jsx', 'Xóa mềm môn'],
  'GET /subjects/{subject_id}/students': ['catalog/ServerDetailPage.jsx', 'Danh sách ghi danh, q/sort/phân trang'],
  'POST /subjects/{subject_id}/students': ['catalog/ServerDetailPage.jsx', 'Ghi danh, enrollment_status'],
  'DELETE /subjects/{subject_id}/students/{student_id}': ['catalog/ServerDetailPage.jsx', 'Bỏ khỏi môn'],
  'GET /checkins': ['reports/ServerReportsPage.jsx', 'Lịch sử theo môn/mã SV/khoảng ngày/sort/phân trang'],
  'DELETE /checkins/{checkin_id}': ['reports/ServerReportsPage.jsx', 'Xóa mềm lượt điểm danh'],
  'POST /attendance': ['attendance/ServerAttendancePage.jsx', 'Điểm danh thủ công, UUID ổn định khi retry'],
  'GET /attendance': ['reports/ServerReportsPage.jsx', 'Lượt điểm danh theo môn/ngày'],
  'GET /subjects/{subject_id}/attendance-summary': ['reports/ServerReportsPage.jsx', 'Tổng hợp theo khoảng ngày'],
  'GET /admins': ['catalog/ServerCatalogPage.jsx', 'Danh sách tài khoản; ADMIN chỉ xem chính mình theo API'],
  'GET /admins/{admin_id}': ['catalog/ServerDetailPage.jsx', 'Chi tiết tài khoản theo quyền'],
  'GET /subjects/{subject_id}/email-recipients': ['email/ServerEmailPage.jsx', 'Danh sách người nhận'],
  'POST /subjects/{subject_id}/email-recipients': ['email/ServerEmailPage.jsx', 'Thêm người nhận'],
  'PUT /subjects/{subject_id}/email-recipients/{email_id}': ['email/ServerEmailPage.jsx', 'Sửa người nhận, is_selected'],
  'DELETE /subjects/{subject_id}/email-recipients/{email_id}': ['email/ServerEmailPage.jsx', 'Xóa người nhận'],
  'POST /subjects/{subject_id}/send-report': ['email/ServerEmailPage.jsx', 'Gửi với khoảng ngày tùy chọn, chờ job'],
  'POST /import/csv': ['jobs/CsvImportDialog.jsx', 'Ba loại CSV, subject_id tùy chọn, xem trước và gửi'],
  'GET /jobs/{id}': ['jobs/JobProgress.jsx', 'Polling/tra cứu trạng thái tác vụ'],
}
export function audit() {
  const web = [...operations.keys()].filter(key => !key.includes('/sync/'))
  const excluded = [...operations.keys()].filter(key => key.includes('/sync/'))
  const missing = web.filter(key => !coverage[key])
  const extra = Object.keys(coverage).filter(key => !operations.has(key))
  for (const [file] of Object.values(coverage)) if (!fs.existsSync(new URL(`../frontend/src/server/${file}`, import.meta.url))) extra.push(`File không có: ${file}`)
  return { web, excluded, missing, extra, duplicates }
}
if (process.argv[1] && new URL(import.meta.url).pathname.toLowerCase().endsWith(process.argv[1].replaceAll('\\', '/').split('/').at(-1).toLowerCase())) {
  const result = audit()
  console.log(`${result.web.length} Web operations; ${result.excluded.length} Android sync operations excluded.`)
  console.log('Missing UI/controller mapping:', result.missing.length ? result.missing.join(', ') : 'none')
  console.log('Undocumented mapping:', result.extra.length ? result.extra.join(', ') : 'none')
  console.log('Conflicting duplicate paths in original YAML:', result.duplicates.join(', '))
  for (const key of result.web) console.log(`${key} -> ${coverage[key]?.join(' · ') || 'MISSING'}`)
  if (result.missing.length || result.extra.length) process.exitCode = 1
}
