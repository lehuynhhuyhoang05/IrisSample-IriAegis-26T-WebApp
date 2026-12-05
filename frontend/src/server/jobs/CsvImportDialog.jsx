import { useState } from 'react'
import { Button, DataTable, Dialog, Field } from '../../ui/index.js'
import { useServer } from '../auth/ServerSessionProvider.jsx'
import { useTask } from '../../shared/use-task.js'
import { RequestError } from '../components/ServerResourceControls.jsx'
import { csvText, download, parseCSV } from '../../shared/csv.js'
import { JobProgress } from './JobProgress.jsx'

const headers = {
  students: [
    'student_id',
    'full_name',
    'phone',
    'email',
    'checkin_password',
    'photo_path',
    'subject_id',
    'class_name',
  ],
  subjects: [
    'subject_id',
    'subject_name',
    'time_slot',
    'created_by',
    'instructor_id',
    'subject_status',
    'semester_start_date',
    'semester_end_date',
  ],
  admin: [
    'admin_id',
    'email',
    'full_name',
    'password',
    'phone',
    'date_of_birth',
    'gender',
    'role',
    'admin_code',
    'description',
  ],
}

export function CsvImportDialog({ type, initialSubjectId = '', onClose }) {
  const { api } = useServer(),
    task = useTask()
  const [file, setFile] = useState(null),
    [preview, setPreview] = useState([]),
    [jobId, setJobId] = useState('')
  const [subjectId, setSubjectId] = useState(initialSubjectId)
  async function choose(next) {
    setFile(null)
    setPreview([])
    task.setError('')
    if (!next) return
    try {
      if (next.size > 1000000)
        throw new Error('Chọn file CSV tối đa 1 MB, không quá 500 dòng cho bản Web này.')
      const rows = parseCSV(await next.text())
      if (!rows.length) throw new Error('File chưa có dòng dữ liệu.')
      const required =
        type === 'students'
          ? ['student_id', 'full_name']
          : type === 'subjects'
            ? ['subject_id', 'subject_name']
            : ['email', 'full_name']
      if (required.some(key => !Object.hasOwn(rows[0], key)))
        throw new Error(`Thiếu cột bắt buộc: ${required.join(', ')}.`)
      setFile(next)
      setPreview(rows.slice(0, 5).map((row, id) => ({ ...row, id })))
    } catch (error) {
      task.setError(error.message)
    }
  }
  return (
    <Dialog
      open
      title="Nhập CSV lên server"
      onClose={() => {
        if (!task.busy) onClose()
      }}
      footer={
        <>
          <Button variant="secondary" disabled={task.busy} onClick={onClose}>
            Đóng
          </Button>
          {!jobId && (
            <Button
              disabled={!file}
              busy={task.busy}
              onClick={() =>
                task.run(async signal => {
                  const body = new FormData()
                  body.set('type', type)
                  body.set('file', file)
                  if (type === 'students' && subjectId.trim())
                    body.set('subject_id', subjectId.trim())
                  const result = await api.request('/import/csv', { method: 'POST', body, signal })
                  if (!result.job_id)
                    throw new Error('Server chưa trả mã tác vụ. Kiểm tra trước khi gửi lại file.')
                  setJobId(result.job_id)
                })
              }
            >
              Gửi file để xử lý
            </Button>
          )}
        </>
      }
    >
      <RequestError error={task.error} />
      {jobId ? (
        <>
          <p>Server đã nhận file. Đóng cửa sổ không hủy tác vụ đang chạy.</p>
          <JobProgress id={jobId} />
        </>
      ) : (
        <div className="portal-form">
          <Button
            variant="quiet"
            onClick={() => download(csvText(headers[type], []), `mau-${type}-server.csv`)}
          >
            Tải mẫu CSV
          </Button>
          {type === 'students' && (
            <Field
              label="Mã môn ghi danh (tùy chọn)"
              value={subjectId}
              onChange={e => setSubjectId(e.target.value)}
              hint="Áp dụng cho file nhập sinh viên khi muốn ghi danh vào một môn."
            />
          )}
          <Field
            label="File CSV UTF-8"
            type="file"
            accept=".csv,text/csv"
            onChange={e => choose(e.target.files?.[0])}
          />
          {preview.length > 0 && (
            <>
              <p>Xem trước {preview.length} dòng đầu; server kiểm tra từng dòng khi nhập.</p>
              <DataTable
                caption="Xem trước CSV"
                rows={preview}
                columns={headers[type].slice(0, 3).map(key => ({ key, label: key }))}
              />
            </>
          )}
        </div>
      )}
    </Dialog>
  )
}
