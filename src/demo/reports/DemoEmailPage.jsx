import { useState } from 'react'
import { Download, FileUp, Plus, Send, Trash2 } from '../../ui/icons.js'
import {
  Badge,
  Button,
  DataTable,
  Dialog,
  Field,
  IconButton,
  Notice,
  PageHeader,
} from '../../ui/index.js'
import { useDemo } from '../data/DemoProvider.jsx'
import { useTask } from '../../shared/use-task.js'
import { coursesFor, dateLabel, today } from '../data/demo-domain.js'
import { Confirm, ErrorNotice, go, ImportDialog } from '../components/DemoControls.jsx'
import { download } from '../../shared/csv.js'
import { reportCSV, reportRows } from './report-data.js'

export function DemoEmailPage({ initialCourse, params = new URLSearchParams() }) {
  const { db, actor, write, simulate } = useDemo(),
    task = useTask()
  const courses = coursesFor(db, actor)
  const [courseId, setCourseId] = useState(initialCourse || courses[0]?.id || ''),
    [dialog, setDialog] = useState(false),
    [recipient, setRecipient] = useState({ name: '', email: '' }),
    [remove, setRemove] = useState(null),
    [importing, setImporting] = useState(false),
    [preview, setPreview] = useState(false),
    [sent, setSent] = useState(false)
  const course = courses.find(c => c.id === courseId),
    recipients = db.recipients.filter(r => r.courseId === course?.id)
  const history = db.outbox.filter(row => row.courseId === course?.id)
  const [report, setReport] = useState(() => ({
    mode: params.get('mode') || 'history',
    date: params.get('date') || today(),
    scheduleId: params.get('schedule') || '',
    from: params.get('from') || '1900-01-01',
    to: params.get('to') || '9999-12-31',
    query: params.get('q') || '',
    status: params.get('status') || 'all',
  }))
  const records = reportRows(db, course, report)
  const [excluded, setExcluded] = useState([]),
    [exported, setExported] = useState('')
  const selectedRecipients = recipients.filter(r => !excluded.includes(r.id))
  const attachmentKey = JSON.stringify([courseId, report, records])
  function exportAttachment() {
    download(reportCSV(records, report.mode, report.date), courseId + '-dinh-kem.csv')
    setExported(attachmentKey)
  }
  return (
    <>
      <PageHeader title="Người nhận & email" />
      <Field
        as="select"
        label="Môn học"
        value={courseId}
        onChange={e => {
          task.cancel()
          setCourseId(e.target.value)
          setReport({ ...report, scheduleId: '' })
          setSent(false)
          setPreview(false)
          setExcluded([])
          setExported('')
        }}
        options={[
          { value: '', label: 'Chọn môn học' },
          ...courses.map(c => ({ value: c.id, label: c.name })),
        ]}
      />
      <details className="portal-help">
        <summary>Phạm vi báo cáo đính kèm</summary>
        <p>
          {
            { session: 'Theo buổi học', semester: 'Tổng hợp học kỳ', history: 'Lịch sử ghi nhận' }[
              report.mode
            ]
          }{' '}
          · {records.length} kết quả
          {report.mode === 'session'
            ? ` · ${dateLabel(report.date)}`
            : ` · ${report.from === '1900-01-01' ? 'Từ đầu' : dateLabel(report.from)} đến ${report.to === '9999-12-31' ? 'hiện tại' : dateLabel(report.to)}`}
          {report.query ? ` · Tìm: ${report.query}` : ''}
          {report.status !== 'all' ? ` · ${report.status}` : ''}
        </p>
        <Button
          variant="quiet"
          onClick={() =>
            go(
              `reports?${new URLSearchParams({ course: courseId, mode: report.mode, date: report.date, schedule: report.scheduleId, from: report.from, to: report.to, q: report.query, status: report.status })}`
            )
          }
        >
          Chọn lại bộ lọc tại báo cáo
        </Button>
      </details>
      <section className="portal-section">
        <div className="portal-section-heading">
          <h2>Người nhận ({recipients.length})</h2>
          <div className="ui-actions">
            <Button
              variant="secondary"
              icon={FileUp}
              disabled={!course}
              onClick={() => setImporting(true)}
            >
              Nhập CSV
            </Button>
            <Button
              icon={Plus}
              disabled={!course}
              onClick={() => {
                setRecipient({ name: '', email: '' })
                task.setError('')
                setDialog(true)
              }}
            >
              Thêm người nhận
            </Button>
          </div>
        </div>
        <label className="portal-check">
          <input
            type="checkbox"
            aria-label="Chọn tất cả người nhận"
            checked={recipients.length > 0 && selectedRecipients.length === recipients.length}
            onChange={e => setExcluded(e.target.checked ? [] : recipients.map(r => r.id))}
          />
          <span>
            Chọn tất cả ({selectedRecipients.length}/{recipients.length})
          </span>
        </label>
        <DataTable
          caption="Người nhận báo cáo"
          rows={recipients}
          columns={[
            {
              key: 'selected',
              label: 'Chọn',
              render: r => (
                <label className="portal-check">
                  <input
                    type="checkbox"
                    aria-label={`Chọn ${r.email}`}
                    checked={!excluded.includes(r.id)}
                    onChange={e =>
                      setExcluded(prev =>
                        e.target.checked ? prev.filter(id => id !== r.id) : [...prev, r.id]
                      )
                    }
                  />
                  <span className="ui-sr-only">{r.email}</span>
                </label>
              ),
            },
            { key: 'name', label: 'Tên' },
            { key: 'email', label: 'Email' },
            {
              key: 'actions',
              label: 'Thao tác',
              render: r => (
                <div className="ui-actions">
                  <Button
                    variant="quiet"
                    onClick={() => {
                      setRecipient(r)
                      task.setError('')
                      setDialog(true)
                    }}
                  >
                    Sửa
                  </Button>
                  <IconButton label={`Xóa ${r.email}`} icon={Trash2} onClick={() => setRemove(r)} />
                </div>
              ),
            },
          ]}
        />
      </section>
      <section className="portal-section">
        <h2>Gửi báo cáo</h2>
        <p>
          Đính kèm đúng báo cáo và bộ lọc đã chọn. Chỉ mô phỏng việc gửi; không có email thật được
          gửi đi.
        </p>
        <div className="ui-actions">
          <Button variant="secondary" icon={Download} disabled={!course} onClick={exportAttachment}>
            Xuất CSV đính kèm
          </Button>
          <Button
            icon={Send}
            disabled={!selectedRecipients.length || exported !== attachmentKey}
            onClick={() => {
              setPreview(true)
              task.setError('')
              setSent(false)
            }}
          >
            Xem trước email
          </Button>
        </div>
        {sent && (
          <Notice tone="success" title="Đã ghi nhận gửi giả lập">
            Kiểm tra mục lịch sử bên dưới. Không có thư được gửi đến hộp thư thật.
          </Notice>
        )}
      </section>
      <section className="portal-section">
        <h2>Lịch sử gửi giả lập</h2>
        <DataTable
          caption="Lịch sử email demo"
          rows={history}
          columns={[
            { key: 'subject', label: 'Tiêu đề' },
            { key: 'at', label: 'Thời gian', render: r => new Date(r.at).toLocaleString('vi-VN') },
            { key: 'recipientCount', label: 'Người nhận' },
            {
              key: 'status',
              label: 'Trạng thái',
              render: () => <Badge>Giả lập · chưa gửi thật</Badge>,
            },
          ]}
        />
      </section>
      {dialog && (
        <Dialog
          open
          title={recipient.id ? 'Sửa người nhận' : 'Thêm người nhận'}
          onClose={() => setDialog(false)}
          footer={
            <>
              <Button variant="secondary" onClick={() => setDialog(false)}>
                Hủy
              </Button>
              <Button type="submit" form="recipient-form" busy={task.busy}>
                Lưu người nhận
              </Button>
            </>
          }
        >
          <form
            id="recipient-form"
            className="portal-form"
            onSubmit={e => {
              e.preventDefault()
              task.run(() => {
                write({ type: 'recipient', row: { ...recipient, courseId } })
                setDialog(false)
              })
            }}
          >
            <ErrorNotice error={task.error} />
            <Field
              label="Tên người nhận"
              value={recipient.name}
              onChange={e => setRecipient({ ...recipient, name: e.target.value })}
              autoFocus
              required
            />
            <Field
              label="Email người nhận"
              type="email"
              value={recipient.email}
              onChange={e => setRecipient({ ...recipient, email: e.target.value.trim() })}
              required
            />
          </form>
        </Dialog>
      )}
      {preview && course && (
        <Dialog
          open
          title="Xem trước email báo cáo"
          onClose={task.busy ? () => {} : () => setPreview(false)}
          footer={
            <>
              <Button variant="secondary" disabled={task.busy} onClick={() => setPreview(false)}>
                Đóng
              </Button>
              <Button
                icon={Send}
                busy={task.busy}
                onClick={() =>
                  task.run(async signal => {
                    await simulate(signal)
                    write({
                      type: 'email',
                      courseId,
                      recipientIds: selectedRecipients.map(r => r.id),
                      attachmentReady: exported === attachmentKey,
                      subject: `Báo cáo điểm danh · ${course.name}`,
                    })
                    setPreview(false)
                    setSent(true)
                  })
                }
              >
                Gửi giả lập
              </Button>
            </>
          }
        >
          <dl className="portal-details">
            <dt>Đến</dt>
            <dd>{selectedRecipients.map(r => r.email).join(', ')}</dd>
            <dt>Tiêu đề</dt>
            <dd>Báo cáo điểm danh · {course.name}</dd>
            <dt>Nội dung</dt>
            <dd>
              Báo cáo môn {course.id}, gồm {records.length} kết quả theo phạm vi đã chọn.
            </dd>
          </dl>
          <Button
            variant="secondary"
            icon={Download}
            onClick={() =>
              download(reportCSV(records, report.mode, report.date), `${courseId}-dinh-kem.csv`)
            }
          >
            Tải bản đính kèm mẫu
          </Button>
          <ErrorNotice error={task.error} />
        </Dialog>
      )}
      {remove && (
        <Confirm
          title="Xóa người nhận?"
          description={remove.email}
          onClose={() => setRemove(null)}
          onConfirm={() => write({ type: 'delete', entity: 'recipients', id: remove.id })}
        />
      )}
      {importing && (
        <ImportDialog entity="recipients" courseId={courseId} onClose={() => setImporting(false)} />
      )}
    </>
  )
}
