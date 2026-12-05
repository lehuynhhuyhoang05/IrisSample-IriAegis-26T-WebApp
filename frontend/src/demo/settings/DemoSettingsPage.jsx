import { useState } from 'react'
import { RotateCcw } from '../../ui/icons.js'
import { Button, DataTable, Field, PageHeader } from '../../ui/index.js'
import { useDemo } from '../data/DemoProvider.jsx'
import { isSuper, seedData } from '../data/demo-domain.js'
import { Confirm } from '../components/DemoControls.jsx'

export function DemoSettingsPage() {
  const { db, actor, scenario, setScenario, persist, logout } = useDemo()
  const [reset, setReset] = useState('')
  return (
    <>
      <PageHeader
        eyebrow="MÔI TRƯỜNG THỬ NGHIỆM"
        title="Thiết lập demo"
        description="Chọn kịch bản để kiểm tra các trạng thái chưa có server hoặc module liveness."
      />
      <section className="portal-section">
        <h2>Kết nối giả lập</h2>
        <Field
          as="select"
          label="Kịch bản phản hồi"
          value={scenario}
          onChange={e => setScenario(e.target.value)}
          options={[
            { value: 'success', label: 'Thành công · khoảng 0,4 giây' },
            { value: 'slow', label: 'Chậm · khoảng 1,8 giây' },
            { value: 'error', label: 'Lỗi kết nối · cho phép thử lại' },
          ]}
        />
        <p>
          Áp dụng cho đăng nhập, xác thực điểm danh và gửi email giả lập. CRUD cục bộ vẫn hoạt động.
        </p>
      </section>
      <section className="portal-section">
        <h2>Mống mắt & xác thực thiết bị</h2>
        <p>
          Chưa kết nối thiết bị mống mắt. Các thao tác trong chế độ Demo dùng mật khẩu tài khoản để
          xác nhận.
        </p>
      </section>
      {isSuper(actor) && (
        <section className="portal-section">
          <h2>Khởi tạo lại dữ liệu</h2>
          <p>
            Chỉ thay dữ liệu demo tại trình duyệt này. Xuất bản sao lưu trước nếu cần giữ các thao
            tác đã làm.
          </p>
          <div className="ui-actions">
            <Button variant="secondary" icon={RotateCcw} onClick={() => setReset('seed')}>
              Nạp lại dữ liệu mẫu
            </Button>
            <Button variant="danger" onClick={() => setReset('empty')}>
              Thử khởi tạo lần đầu
            </Button>
          </div>
        </section>
      )}
      <section className="portal-section">
        <h2>Nhật ký thao tác cục bộ</h2>
        <DataTable
          caption="Nhật ký demo"
          rows={db.audit.filter(a => isSuper(actor) || a.actor === actor.name).slice(0, 30)}
          columns={[
            { key: 'at', label: 'Thời gian', render: a => new Date(a.at).toLocaleString('vi-VN') },
            { key: 'actor', label: 'Người thao tác' },
            {
              key: 'action',
              label: 'Thao tác',
              render: a =>
                ({
                  save: 'Lưu',
                  delete: 'Xóa',
                  enroll: 'Gán môn',
                  unenroll: 'Bỏ khỏi môn',
                  attendance: 'Điểm danh',
                  recipient: 'Lưu người nhận',
                  email: 'Gửi email demo',
                })[a.action] || a.action,
            },
            { key: 'target', label: 'Đối tượng' },
          ]}
        />
        <p className="portal-footnote">
          Nhật ký này có thể sửa từ trình duyệt; không phải audit log bảo mật.
        </p>
      </section>
      {reset && (
        <Confirm
          title={
            reset === 'empty'
              ? 'Xóa dữ liệu demo để khởi tạo lần đầu?'
              : 'Thay bằng dữ liệu mẫu ban đầu?'
          }
          description="Thao tác thay thế hồ sơ, môn, ảnh và lịch sử demo đang có trên trình duyệt này. Phiên đăng nhập sẽ kết thúc."
          requirePassword
          onClose={() => setReset('')}
          onConfirm={() => {
            persist(seedData(reset === 'empty'))
            logout()
          }}
        />
      )}
    </>
  )
}
