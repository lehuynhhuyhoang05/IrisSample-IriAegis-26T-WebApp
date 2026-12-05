import { useEffect, useState } from 'react'
import { Button, Dialog, Field } from '../../ui/index.js'
import { useTask } from '../../shared/use-task.js'
import { formatOptimizationNote, prepareFacePhoto } from '../../shared/prepare-photo.js'
import { useServer } from '../auth/ServerSessionProvider.jsx'
import { useServerResource } from '../api/use-server-resource.js'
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
    subject_id: subjectId || '',
    role: 'ADMIN',
  }))
  const [repeat, setRepeat] = useState('')
  const [faceFile, setFaceFile] = useState(null)
  const [photoNote, setPhotoNote] = useState('')
  const editing = !!row
  const needsSubjectPicker = entity === 'students' && !editing && !subjectId
  const requireSubject = actor.role !== 'SUPER_ADMIN'
  const subjectsResource = useServerResource(needsSubjectPicker ? '/subjects?limit=100' : null)
  const subjectItems = subjectsResource.data?.items || []
  useEffect(() => {
    if (needsSubjectPicker && requireSubject && !values.subject_id && subjectItems.length > 0) {
      setValues(current =>
        current.subject_id ? current : { ...current, subject_id: subjectItems[0].subject_id }
      )
    }
  }, [needsSubjectPicker, requireSubject, subjectItems, values.subject_id])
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
      if (entity === 'students' && editing && values.checkin_password) {
        await api.request(`/students/${encodeURIComponent(row[config.key])}/password`, {
          method: 'POST',
          body: { new_password: values.checkin_password },
          signal,
        })
      }
      if (entity === 'students' && !editing && faceFile) {
        const createdId = result?.student_id || values.student_id?.trim()
        if (createdId) {
          const form = new FormData()
          form.set('file', faceFile, faceFile.type === 'image/png' ? 'face.png' : 'face.jpg')
          await api.request(`/students/${encodeURIComponent(createdId)}/photo`, {
            method: 'POST',
            body: form,
            signal,
          })
        }
      }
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
              !(legacySource && key === 'admin_id')
          )
          .map(([key, label, type, required], index) => (
            <Field
              key={key}
              label={
                editing && key === 'checkin_password'
                  ? 'Đặt lại mật khẩu điểm danh (để trống nếu giữ nguyên)'
                  : label
              }
              type={type}
              required={required}
              disabled={editing && key === config.key}
              autoFocus={index === 0}
              autoComplete={type === 'password' ? 'new-password' : undefined}
              minLength={type === 'password' && (entity === 'admins' || editing) ? 6 : undefined}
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
                        : editing && key === 'checkin_password'
                          ? 'Tối thiểu 6 ký tự. Khi đặt lại, mọi phiên Cổng Sinh viên đang mở của sinh viên này sẽ bị đăng xuất.'
                          : undefined
              }
            />
          ))}
        {needsSubjectPicker && (
          <Field
            label={requireSubject ? 'Ghi danh vào môn' : 'Ghi danh vào môn (tùy chọn)'}
            as="select"
            required={requireSubject}
            disabled={subjectsResource.loading}
            value={values.subject_id}
            onChange={e => setValues({ ...values, subject_id: e.target.value })}
            options={[
              ...(requireSubject
                ? subjectItems.length === 0
                  ? [
                      {
                        value: '',
                        label: subjectsResource.loading
                          ? 'Đang tải danh sách môn…'
                          : 'Bạn chưa phụ trách môn học nào',
                      },
                    ]
                  : []
                : [{ value: '', label: 'Chưa ghi danh (chỉ lưu hồ sơ)' }]),
              ...subjectItems.map(item => ({
                value: item.subject_id,
                label: `${item.subject_id} · ${item.subject_name}`,
              })),
            ]}
            hint={
              requireSubject
                ? 'Sinh viên được ghi danh ngay vào môn bạn chọn để xuất hiện ở danh sách và điểm danh.'
                : 'Chọn môn để ghi danh ngay hoặc để trống nếu chỉ lưu hồ sơ.'
            }
          />
        )}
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
        {entity === 'students' && !editing && (
          <>
            <Field
              label="Ảnh khuôn mặt đăng ký ngay (tùy chọn)"
              type="file"
              accept="image/*"
              onChange={async e => {
                const input = e.target
                const next = input.files?.[0] || null
                setPhotoNote('')
                if (!next) {
                  setFaceFile(null)
                  return
                }
                task.setError('')
                try {
                  const prepared = await prepareFacePhoto(next)
                  setFaceFile(prepared.blob)
                  setPhotoNote(formatOptimizationNote(prepared))
                } catch (err) {
                  setFaceFile(null)
                  input.value = ''
                  task.setError(err?.message || 'Không đọc được tệp ảnh này.')
                }
              }}
              hint="Hỗ trợ JPEG, PNG, WebP — ảnh dung lượng lớn sẽ tự động nén gọn để đăng ký khuôn mặt ngay."
            />
            {photoNote && (
              <p role="status" className="server-feedback" style={{ padding: 0 }}>
                {photoNote}
              </p>
            )}
          </>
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
