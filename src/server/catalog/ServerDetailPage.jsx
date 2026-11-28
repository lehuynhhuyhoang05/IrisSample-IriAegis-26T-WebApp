import { useState } from 'react'
import { Badge, Button, DataTable, Dialog, Field, PageHeader, SearchField } from '../../ui/index.js'
import { useTask } from '../../shared/use-task.js'
import { useServer } from '../auth/ServerSessionProvider.jsx'
import { queryString, unwrap } from '../api/api-client.js'
import { useServerResource } from '../api/use-server-resource.js'
import {
  Pager,
  RequestError,
  ResourceState,
  ServerConfirm,
  Unavailable,
} from '../components/ServerResourceControls.jsx'
import { CsvImportDialog } from '../jobs/CsvImportDialog.jsx'
import { sortValue } from '../api/api-contract.js'
import { entities } from './catalog-entities.js'
import { ServerEntityForm } from './ServerEntityForm.jsx'
import { StudentPhotoDialog } from './StudentPhotoDialog.jsx'

export function ServerDetailPage({ entity, id, params }) {
  const config = entities[entity],
    { api, actor } = useServer()
  const unlockTask = useTask()
  const forbidden = entity === 'admins' && actor.role !== 'SUPER_ADMIN' && actor.admin_id !== id
  const resource = useServerResource(forbidden ? null : `${config.path}/${encodeURIComponent(id)}`)
  const [editing, setEditing] = useState(false),
    [photo, setPhoto] = useState(false)
  const back = params.get('return')?.startsWith(`#/app/${entity}`)
    ? params.get('return')
    : `#/app/${entity}`
  if (forbidden)
    return (
      <Unavailable title="Không có quyền">
        Bạn không có quyền xem hồ sơ quản trị viên này.
      </Unavailable>
    )
  return (
    <>
      <a className="server-back" href={back}>
        ← {config.label}
      </a>
      <ResourceState resource={resource}>
        {data => {
          const row = unwrap(data, config.detail)
          return (
            <>
              <PageHeader
                title={row[config.name] || id}
                description={id}
                actions={
                  entity !== 'admins' && (
                    <Button variant="secondary" onClick={() => setEditing(true)}>
                      Sửa thông tin
                    </Button>
                  )
                }
              />
              <section className="server-card">
                <dl className="server-details">
                  {(entity === 'courses'
                    ? [
                        ['time_slot', 'Lịch học'],
                        ['subject_status', 'Trạng thái'],
                        ['instructor_id', 'Giảng viên'],
                        ['semester_start_date', 'Bắt đầu học kỳ'],
                        ['semester_end_date', 'Kết thúc học kỳ'],
                      ]
                    : [
                        ['email', 'Email'],
                        ['phone', 'Điện thoại'],
                        ...(entity === 'admins'
                          ? [
                              ['admin_code', 'Mã giảng viên'],
                              ['role', 'Vai trò'],
                              ['date_of_birth', 'Ngày sinh'],
                              ['gender', 'Giới tính'],
                              ['description', 'Mô tả'],
                            ]
                          : []),
                      ]
                  ).map(([key, label]) => {
                    let display = row[key] || 'Chưa cập nhật'
                    if (key === 'subject_status' && row[key] === 'ASSIGNED') {
                      display = 'Đang phụ trách'
                    } else if (key === 'role') {
                      display = row[key] === 'SUPER_ADMIN' ? 'Super Admin' : 'Giảng viên'
                    }
                    return (
                      <div key={key}>
                        <dt>{label}</dt>
                        <dd>{display}</dd>
                      </div>
                    )
                  })}
                </dl>
              </section>
              {entity === 'courses' && <SubjectStudents id={id} />}
              {entity === 'students' && (
                <section className="server-card">
                  <div className="attendance-method-head">
                    <h2>Dữ liệu khuôn mặt</h2>
                    {typeof row.has_face_template === 'boolean' && (
                      <Badge tone={row.has_face_template ? 'success' : 'warning'}>
                        {row.has_face_template
                          ? row.face_locked
                            ? 'Đã đăng ký · Khóa'
                            : 'Đã đăng ký'
                          : 'Chưa đăng ký'}
                      </Badge>
                    )}
                  </div>
                  <RequestError error={unlockTask.error} />
                  {typeof row.has_face_template === 'boolean' && (
                    <p className="ui-hint">
                      {row.has_face_template
                        ? row.face_locked
                          ? 'Đã đăng ký khuôn mặt và đang khóa chống thay đổi hộ (từ Cổng Sinh viên).'
                          : 'Đã đăng ký khuôn mặt — sẵn sàng cho Kiosk 1:N và điểm danh QR.'
                        : 'Chưa có dữ liệu khuôn mặt cho điểm danh AI. Bạn có thể tải ảnh hoặc để sinh viên tự đăng ký qua Cổng Sinh viên.'}
                    </p>
                  )}
                  <div className="ui-actions" style={{ marginTop: 12 }}>
                    <Button variant="secondary" onClick={() => setPhoto(true)}>
                      Xem / cập nhật ảnh
                    </Button>
                    {row.face_locked && (
                      <Button
                        variant="quiet"
                        busy={unlockTask.busy}
                        onClick={() =>
                          unlockTask.run(async signal => {
                            await api.request(`/students/${encodeURIComponent(id)}/face/unlock`, {
                              method: 'POST',
                              body: {},
                              signal,
                            })
                            resource.reload()
                          })
                        }
                      >
                        Mở khóa cho SV đăng ký lại
                      </Button>
                    )}
                  </div>
                </section>
              )}
              {entity === 'admins' && (
                <Unavailable title="Cập nhật hồ sơ">
                  Đặc tả hiện chưa có API sửa/xóa quản trị viên hoặc ảnh quản trị viên.
                  {actor.admin_id === id ? ' Bạn có thể đổi mật khẩu trong Hồ sơ của tôi.' : ''}
                </Unavailable>
              )}
              {editing && (
                <ServerEntityForm
                  entity={entity}
                  row={row}
                  onClose={() => setEditing(false)}
                  onSaved={() => {
                    setEditing(false)
                    resource.reload()
                  }}
                />
              )}
              {photo && (
                <StudentPhotoDialog
                  id={id}
                  onClose={() => {
                    setPhoto(false)
                    resource.reload()
                  }}
                />
              )}
            </>
          )
        }}
      </ResourceState>
    </>
  )
}

function SubjectStudents({ id }) {
  const { api } = useServer(),
    task = useTask()
  const [offset, setOffset] = useState(0),
    [query, setQuery] = useState(''),
    [search, setSearch] = useState(''),
    [enrolling, setEnrolling] = useState(false),
    [studentId, setStudentId] = useState(''),
    [removing, setRemoving] = useState(null),
    [adding, setAdding] = useState(false),
    [sort, setSort] = useState(''),
    [status, setStatus] = useState('Enrolled'),
    [importing, setImporting] = useState(false)
  const path = `/subjects/${encodeURIComponent(id)}/students`,
    resource = useServerResource(
      path + queryString({ limit: 25, offset, q: search, sort: sortValue(sort) })
    )
  return (
    <section className="server-section">
      <div className="portal-section-heading">
        <h2>Sinh viên trong môn</h2>
        <Button
          onClick={() => {
            task.setError('')
            setEnrolling(true)
          }}
        >
          Ghi danh sinh viên
        </Button>
      </div>
      <div className="ui-actions server-context-actions">
        <a
          className="ui-button ui-button--primary"
          href={`#/app/attendance?course=${encodeURIComponent(id)}`}
        >
          Mở điểm danh →
        </a>
        <a
          className="ui-button ui-button--secondary"
          href={`#/app/reports?course=${encodeURIComponent(id)}`}
        >
          Lịch sử điểm danh
        </a>
        <Button variant="secondary" onClick={() => setAdding(true)}>
          Tạo sinh viên mới
        </Button>
        <Button variant="quiet" onClick={() => setImporting(true)}>
          Nhập CSV vào môn
        </Button>
      </div>
      <form
        className="server-search"
        onSubmit={e => {
          e.preventDefault()
          setSearch(query)
          setOffset(0)
        }}
      >
        <SearchField
          value={query}
          onChange={e => setQuery(e.target.value)}
          placeholder="Tìm trong môn…"
        />
        <Button variant="secondary" type="submit">
          Tìm kiếm
        </Button>
      </form>
      <details className="server-filters">
        <summary>Sắp xếp danh sách</summary>
        <Field
          label="Thứ tự sinh viên"
          as="select"
          value={sort}
          onChange={e => {
            setSort(e.target.value)
            setOffset(0)
          }}
          options={[
            { value: '', label: 'Mặc định của server' },
            { value: 'full_name', label: 'Họ tên tăng dần' },
            { value: '-full_name', label: 'Họ tên giảm dần' },
            { value: 'student_id', label: 'Mã sinh viên tăng dần' },
          ]}
        />
      </details>
      <ResourceState resource={resource}>
        {data => (
          <>
            <DataTable
              variant="server-card-table"
              caption="Sinh viên trong môn"
              rowKey="student_id"
              rows={data.items || []}
              columns={[
                {
                  key: 'full_name',
                  label: 'Sinh viên',
                  render: row => (
                    <span>
                      <a
                        className="server-student-link"
                        href={`#/app/students/${encodeURIComponent(row.student_id)}`}
                      >
                        {row.full_name}
                      </a>
                      <small className="portal-block-muted">{row.student_id}</small>
                    </span>
                  ),
                },
                {
                  key: 'has_face_template',
                  label: 'Khuôn mặt',
                  render: row =>
                    row.has_face_template ? (
                      <Badge tone="success">Đã đăng ký</Badge>
                    ) : (
                      <Badge>Chưa có</Badge>
                    ),
                },
                {
                  key: 'enrollment_status',
                  label: 'Trạng thái ghi danh',
                  render: row => (
                    <Badge tone="success">
                      {row.enrollment_status === 'Enrolled'
                        ? 'Đang học (Enrolled)'
                        : row.enrollment_status}
                    </Badge>
                  ),
                },
                {
                  key: 'actions',
                  label: 'Thao tác',
                  render: row => (
                    <Button variant="quiet" onClick={() => setRemoving(row)}>
                      Bỏ khỏi môn
                    </Button>
                  ),
                },
              ]}
            />
            <Pager total={data.total} offset={offset} onChange={setOffset} />
          </>
        )}
      </ResourceState>
      {enrolling && (
        <Dialog
          open
          title="Ghi danh vào môn"
          description={id}
          onClose={() => {
            if (!task.busy) setEnrolling(false)
          }}
          footer={
            <>
              <Button variant="secondary" onClick={() => setEnrolling(false)} disabled={task.busy}>
                Hủy
              </Button>
              <Button type="submit" form="enrollment" busy={task.busy}>
                Ghi danh
              </Button>
            </>
          }
        >
          <form
            id="enrollment"
            className="portal-form"
            onSubmit={e => {
              e.preventDefault()
              task.run(async signal => {
                await api.request(path, {
                  method: 'POST',
                  body: { student_id: studentId.trim(), enrollment_status: status || null },
                  signal,
                })
                setEnrolling(false)
                setStudentId('')
                resource.reload()
              })
            }}
          >
            <RequestError error={task.error} />
            <Field
              label="Mã sinh viên đã có"
              autoFocus
              required
              value={studentId}
              onChange={e => setStudentId(e.target.value)}
            />
            <Field
              label="Trạng thái ghi danh"
              value={status}
              onChange={e => setStatus(e.target.value)}
              hint="Mặc định Enrolled; dùng giá trị thống nhất với server."
            />
          </form>
        </Dialog>
      )}
      {adding && (
        <ServerEntityForm
          entity="students"
          subjectId={id}
          onClose={() => setAdding(false)}
          onSaved={() => {
            setAdding(false)
            resource.reload()
          }}
        />
      )}
      {importing && (
        <CsvImportDialog
          type="students"
          initialSubjectId={id}
          onClose={() => {
            setImporting(false)
            resource.reload()
          }}
        />
      )}
      {removing && (
        <ServerConfirm
          title={`Bỏ ${removing.full_name || removing.student_id} khỏi môn?`}
          description="Chỉ hủy ghi danh vào môn này. Hồ sơ sinh viên được giữ lại."
          actionLabel="Bỏ khỏi môn"
          onClose={() => setRemoving(null)}
          onConfirm={async signal => {
            await api.request(`${path}/${encodeURIComponent(removing.student_id)}`, {
              method: 'DELETE',
              signal,
            })
            resource.reload()
          }}
        />
      )}
    </section>
  )
}
