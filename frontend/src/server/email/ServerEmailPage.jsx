import { useState } from 'react'
import { Button, DataTable, Dialog, EmptyState, Field, PageHeader } from '../../ui/index.js'
import { useTask } from '../../shared/use-task.js'
import { useServer } from '../auth/ServerSessionProvider.jsx'
import { useServerResource } from '../api/use-server-resource.js'
import {
  ResourceState,
  RequestError,
  ServerConfirm,
} from '../components/ServerResourceControls.jsx'
import { SubjectPicker } from '../catalog/SubjectPicker.jsx'
import { JobProgress } from '../jobs/JobProgress.jsx'
import { reportBody } from '../api/api-contract.js'
import RecipientImportDialog from './RecipientImportDialog.jsx'

export function ServerEmailPage({ params }) {
  const { api } = useServer(),
    task = useTask()
  const [course, setCourse] = useState(params.get('course') || ''),
    [from, setFrom] = useState(params.get('date_from') || ''),
    [to, setTo] = useState(params.get('date_to') || '')
  const [form, setForm] = useState(null),
    [removing, setRemoving] = useState(null),
    [preview, setPreview] = useState(false),
    [job, setJob] = useState('')
  const [importing, setImporting] = useState(false)
  const path = `/subjects/${encodeURIComponent(course)}/email-recipients`,
    resource = useServerResource(course ? path : null)
  function changeCourse(value) {
    task.cancel()
    task.setError('')
    setCourse(value)
    setJob('')
    setPreview(false)
  }
  const recipients = resource.data?.items || [],
    selected = recipients.filter(row => row.is_selected ?? true)
  const returnPath = params.get('return')
  function selectRecipients(rows, value) {
    task.run(async signal => {
      let changed = 0
      const updates = rows.filter(row => (row.is_selected ?? true) !== value)
      try {
        for (const row of updates) {
          if (signal.aborted) throw new DOMException('Đã hủy', 'AbortError')
          await api.request(`${path}/${row.email_id}`, {
            method: 'PUT',
            signal,
            body: {
              email_address: row.email_address,
              recipient_name: row.recipient_name,
              is_selected: value,
            },
          })
          changed++
        }
      } catch (failure) {
        if (signal.aborted) throw failure
        throw new Error(`Đã cập nhật ${changed}/${updates.length} người nhận. ${failure.message}`, {
          cause: failure,
        })
      } finally {
        resource.reload()
        setJob('')
      }
    })
  }
  return (
    <>
      {returnPath?.startsWith('#/app/reports?') && (
        <a className="server-return" href={returnPath}>
          ← Quay lại báo cáo
        </a>
      )}
      <PageHeader title="Email báo cáo" />
      <div className="server-filter-card">
        <SubjectPicker
          value={course}
          onChange={value => {
            changeCourse(value)
            setImporting(false)
          }}
        />
        {course && (
          <>
            <Field
              label="Từ ngày"
              type="date"
              value={from}
              onChange={e => {
                setFrom(e.target.value)
                setJob('')
              }}
            />
            <Field
              label="Đến ngày"
              type="date"
              value={to}
              min={from}
              onChange={e => {
                setTo(e.target.value)
                setJob('')
              }}
            />
          </>
        )}
      </div>
      {!course && <EmptyState title="Chọn môn học để quản lý người nhận và gửi báo cáo email" />}
      {course && (
        <>
          <div className="portal-section-heading">
            <h2>Người nhận</h2>
            <div className="ui-actions">
              <Button
                variant="secondary"
                disabled={resource.loading || !!resource.error || task.busy}
                onClick={() => setImporting(true)}
              >
                Nhập CSV
              </Button>
              <Button
                variant="secondary"
                disabled={task.busy}
                onClick={() =>
                  setForm({ email_address: '', recipient_name: '', is_selected: true })
                }
              >
                Thêm người nhận
              </Button>
            </div>
          </div>
          {recipients.length > 0 && (
            <label className="portal-check">
              <input
                type="checkbox"
                aria-label="Chọn tất cả người nhận"
                checked={selected.length === recipients.length}
                ref={node => {
                  if (node)
                    node.indeterminate = selected.length > 0 && selected.length < recipients.length
                }}
                disabled={task.busy || resource.loading || !!resource.error}
                onChange={e => selectRecipients(recipients, e.target.checked)}
              />
              Chọn tất cả ({selected.length}/{recipients.length})
            </label>
          )}
          {task.busy && <p role="status">Đang cập nhật người nhận…</p>}
          <ResourceState resource={resource}>
            {data => (
              <DataTable
                variant="server-card-table"
                rowKey="email_id"
                caption="Người nhận báo cáo"
                rows={data.items || []}
                columns={[
                  {
                    key: 'email_address',
                    label: 'Email',
                    render: row => (
                      <span>
                        <strong>{row.email_address}</strong>
                        <small className="portal-block-muted">{row.recipient_name}</small>
                      </span>
                    ),
                  },
                  {
                    key: 'is_selected',
                    label: 'Nhận báo cáo',
                    render: row => (
                      <label className="portal-check">
                        <input
                          type="checkbox"
                          aria-label={`Chọn ${row.email_address}`}
                          checked={row.is_selected ?? true}
                          disabled={task.busy}
                          onChange={e => selectRecipients([row], e.target.checked)}
                        />
                        {(row.is_selected ?? true) ? 'Được chọn' : 'Không chọn'}
                      </label>
                    ),
                  },
                  {
                    key: 'actions',
                    label: 'Thao tác',
                    render: row => (
                      <div className="ui-actions">
                        <Button variant="quiet" disabled={task.busy} onClick={() => setForm(row)}>
                          Sửa
                        </Button>
                        <Button
                          variant="quiet"
                          disabled={task.busy}
                          onClick={() => setRemoving(row)}
                        >
                          Xóa
                        </Button>
                      </div>
                    ),
                  },
                ]}
                empty={<EmptyState title="Chưa có người nhận" />}
              />
            )}
          </ResourceState>
          <RequestError error={task.error} />
          <section className="server-card">
            <div className="portal-section-heading" style={{ marginBottom: 0 }}>
              <div>
                <h2>Gửi báo cáo qua email</h2>
                <p>
                  {selected.length} người nhận đang được chọn cho môn {course}.
                </p>
              </div>
              <Button
                disabled={
                  task.busy ||
                  resource.loading ||
                  !!resource.error ||
                  !selected.length ||
                  (from && to && from > to) ||
                  !!job
                }
                onClick={() => {
                  task.setError('')
                  setPreview(true)
                }}
              >
                Kiểm tra và gửi báo cáo
              </Button>
            </div>
          </section>
          {job && <JobProgress id={job} />}
        </>
      )}
      {form && (
        <RecipientForm
          path={path}
          row={form}
          onClose={() => setForm(null)}
          onSaved={() => {
            setForm(null)
            setJob('')
            resource.reload()
          }}
        />
      )}
      {importing && (
        <RecipientImportDialog
          course={course}
          existing={recipients}
          onChanged={() => {
            resource.reload()
            setJob('')
          }}
          onClose={() => setImporting(false)}
        />
      )}
      {removing && (
        <ServerConfirm
          title={`Xóa ${removing.email_address}?`}
          description="Người này sẽ không còn trong danh sách nhận báo cáo của môn."
          onClose={() => setRemoving(null)}
          onConfirm={async signal => {
            await api.request(`${path}/${removing.email_id}`, { method: 'DELETE', signal })
            resource.reload()
          }}
        />
      )}
      {preview && (
        <Dialog
          open
          title="Gửi báo cáo điểm danh"
          onClose={() => {
            if (!task.busy) setPreview(false)
          }}
          footer={
            <>
              <Button variant="secondary" disabled={task.busy} onClick={() => setPreview(false)}>
                Quay lại
              </Button>
              <Button
                busy={task.busy}
                onClick={() =>
                  task.run(async signal => {
                    const result = await api.request(
                      `/subjects/${encodeURIComponent(course)}/send-report`,
                      { method: 'POST', body: reportBody(from, to), signal }
                    )
                    if (!result.job_id)
                      throw new Error(
                        'Server chưa trả mã tác vụ gửi báo cáo. Kiểm tra trước khi gửi lại.'
                      )
                    setJob(result.job_id)
                    setPreview(false)
                  })
                }
              >
                Gửi cho {selected.length} người nhận
              </Button>
            </>
          }
        >
          <RequestError error={task.error} />
          <p>
            {course} · {from || 'Không giới hạn đầu'} đến {to || 'không giới hạn cuối'}
          </p>
          <ul>
            {selected.map(row => (
              <li key={row.email_id}>{row.email_address}</li>
            ))}
          </ul>
          <p className="ui-hint">
            Server tạo nội dung báo cáo và gửi qua email. Yêu cầu được đưa vào hàng đợi chưa đồng
            nghĩa email đã gửi xong.
          </p>
        </Dialog>
      )}
    </>
  )
}

function RecipientForm({ path, row, onSaved, onClose }) {
  const { api } = useServer(),
    task = useTask(),
    [values, setValues] = useState({
      email_address: row.email_address,
      recipient_name: row.recipient_name || '',
      is_selected: row.is_selected ?? true,
    })
  return (
    <Dialog
      open
      title={row.email_id ? 'Sửa người nhận' : 'Thêm người nhận'}
      onClose={() => {
        if (!task.busy) onClose()
      }}
      footer={
        <>
          <Button variant="secondary" disabled={task.busy} onClick={onClose}>
            Hủy
          </Button>
          <Button form="recipient-form" type="submit" busy={task.busy}>
            Lưu người nhận
          </Button>
        </>
      }
    >
      <form
        className="portal-form"
        id="recipient-form"
        onSubmit={e => {
          e.preventDefault()
          task.run(async signal => {
            await api.request(path + (row.email_id ? `/${row.email_id}` : ''), {
              method: row.email_id ? 'PUT' : 'POST',
              body: values,
              signal,
            })
            onSaved()
          })
        }}
      >
        <RequestError error={task.error} />
        <Field
          label="Email người nhận"
          autoFocus
          required
          type="email"
          value={values.email_address}
          onChange={e => setValues({ ...values, email_address: e.target.value })}
        />
        <Field
          label="Tên người nhận"
          value={values.recipient_name}
          onChange={e => setValues({ ...values, recipient_name: e.target.value })}
        />
        <label className="portal-check">
          <input
            type="checkbox"
            checked={values.is_selected}
            onChange={e => setValues({ ...values, is_selected: e.target.checked })}
          />
          Chọn nhận báo cáo
        </label>
      </form>
    </Dialog>
  )
}
