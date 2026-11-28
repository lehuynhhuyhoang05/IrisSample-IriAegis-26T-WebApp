import { useState } from 'react'
import { Button, Dialog, Field } from '../../ui/index.js'
import { useTask } from '../../shared/use-task.js'
import { useServer } from '../auth/ServerSessionProvider.jsx'
import { RequestError } from '../components/ServerResourceControls.jsx'
import { entityBody, legacySource } from '../api/api-contract.js'
import { entities } from './catalog-entities.js'

const fields = {
  students: [
    ['student_id', 'Mã sinh viên', 'text', true],
    ['full_name', 'Họ tên', 'text', true],
    ['email', 'Email', 'email'],
    ['phone', 'Số điện thoại', 'tel'],
    ['checkin_password', 'Mật khẩu điểm danh mới', 'password'],
    ['subject_id', 'Mã môn ghi danh (tùy chọn)', 'text'],
  ],
  courses: [
    ['subject_id', 'Mã môn học', 'text', true],
    ['subject_name', 'Tên môn học', 'text', true],
    ['time_slot', 'Lịch học', 'text'],
    ['instructor_id', 'Mã giảng viên phụ trách', 'text'],
    ['subject_status', 'Trạng thái môn', 'text'],
    ['semester_start_date', 'Bắt đầu học kỳ', 'text'],
    ['semester_end_date', 'Kết thúc học kỳ', 'text'],
  ],
  admins: [
    ['full_name', 'Họ tên', 'text', true],
    ['email', 'Email', 'email', true],
    ['admin_id', 'Mã tài khoản (tùy chọn)', 'text'],
    ['admin_code', 'Mã giảng viên', 'text', legacySource],
    ['phone', 'Số điện thoại', 'tel'],
    ['password', 'Mật khẩu ban đầu', 'password', true],
  ],
}

export function ServerEntityForm({ entity, row, subjectId, onSaved, onClose }) {
  const { api, actor } = useServer(),
    task = useTask(),
    config = entities[entity]
  const [values, setValues] = useState(() => ({
    ...Object.fromEntries(
      fields[entity].map(([key]) => [
        key,
        key.includes('password') ? '' : row?.[key] || (key === 'subject_status' ? 'ASSIGNED' : ''),
      ])
    ),
    role: 'ADMIN',
  }))
  const [repeat, setRepeat] = useState('')
  const editing = !!row
  async function save(event) {
    event.preventDefault()
    task.run(async signal => {
      if (entity === 'admins' && values.password !== repeat)
        throw new Error('Hai mật khẩu không khớp.')
      const body = entityBody(entity, values, { editing, role: actor.role, subjectId, repeat })
      const result = await api.request(
        entity === 'admins'
          ? '/auth/register'
          : `${config.path}${editing ? `/${encodeURIComponent(row[config.key])}` : ''}`,
        { method: editing ? 'PUT' : 'POST', body, signal }
      )
      onSaved(result)
    })
  }
  return (
    <Dialog
      open
      title={`${editing ? 'Sửa' : 'Thêm'} ${config.single}`}
      onClose={() => {
        if (!task.busy) onClose()
      }}
      footer={
        <>
          <Button variant="secondary" disabled={task.busy} onClick={onClose}>
            Hủy
          </Button>
          <Button type="submit" form="server-entity" busy={task.busy}>
            Lưu {config.single}
          </Button>
        </>
      }
    >
      <form id="server-entity" className="portal-form" onSubmit={save}>
        <RequestError error={task.error} />
        {fields[entity]
          .filter(
            ([key]) =>
              !(entity === 'courses' && key === 'instructor_id' && actor.role !== 'SUPER_ADMIN') &&
              !(editing && key === 'checkin_password') &&
              !(entity === 'students' && key === 'subject_id' && (editing || !!subjectId)) &&
              !(legacySource && key === 'admin_id')
          )
          .map(([key, label, type, required], index) => (
            <Field
              key={key}
              label={label}
              type={type}
              required={required}
              disabled={editing && key === config.key}
              autoFocus={index === 0}
              autoComplete={type === 'password' ? 'new-password' : undefined}
              minLength={type === 'password' && entity === 'admins' ? 6 : undefined}
              value={values[key]}
              onChange={event => setValues({ ...values, [key]: event.target.value })}
              hint={
                key.startsWith('semester_')
                  ? 'DD/MM/YYYY, ví dụ 01/09/2026'
                  : key === 'time_slot'
                    ? 'Ví dụ: Thứ 2 (07:30 - 09:30)'
                    : key === 'admin_id'
                      ? 'Để trống để server tự sinh mã.'
                      : key === 'subject_status'
                        ? 'Mặc định ASSIGNED; dùng giá trị trạng thái được nhóm server thống nhất.'
                        : key === 'subject_id' && entity === 'students'
                          ? 'Giảng viên nhập mã môn phụ trách để sinh viên hiển thị ngay trong danh sách của mình.'
                          : undefined
              }
            />
          ))}
        {entity === 'admins' && !legacySource && (
          <Field
            label="Vai trò"
            as="select"
            value={values.role}
            onChange={e => setValues({ ...values, role: e.target.value })}
            options={[
              { value: 'ADMIN', label: 'Giảng viên / Admin' },
              { value: 'SUPER_ADMIN', label: 'Super Admin' },
            ]}
          />
        )}
        {entity === 'admins' && (
          <Field
            label="Nhập lại mật khẩu"
            type="password"
            autoComplete="new-password"
            required
            value={repeat}
            onChange={e => setRepeat(e.target.value)}
          />
        )}
        {entity === 'students' && editing && (
          <details className="server-filters">
            <summary>Ảnh tham chiếu đã có</summary>
            <Field
              label="Đường dẫn ảnh tham chiếu"
              value={values.photo_path ?? row.photo_path ?? ''}
              onChange={e => setValues({ ...values, photo_path: e.target.value })}
              hint="Chỉ sửa khi đã có đường dẫn ảnh do server quản lý. Để gửi file mới, dùng Xem / cập nhật ảnh ở trang chi tiết."
            />
          </details>
        )}
      </form>
    </Dialog>
  )
}
