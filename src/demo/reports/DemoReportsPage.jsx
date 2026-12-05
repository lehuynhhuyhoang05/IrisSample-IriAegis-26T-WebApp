import { useState } from 'react'
import { Download } from '../../ui/icons.js'
import {
  Badge,
  Button,
  DataTable,
  Dialog,
  EmptyState,
  Field,
  Notice,
  PageHeader,
  SearchField,
} from '../../ui/index.js'
import { useDemo } from '../data/DemoProvider.jsx'
import {
  classifyAttendance,
  dateLabel,
  fold,
  roster,
  semesterReport,
  statusLabel,
  statusTone,
  today,
} from '../data/demo-domain.js'
import { go, Person } from '../components/DemoControls.jsx'
import { download } from '../../shared/csv.js'
import { reportCSV } from './report-data.js'
import { useCourseFilter, Filters } from '../attendance/AttendanceFilters.jsx'

export function DemoReportsPage({ initialCourse, params }) {
  const { db } = useDemo(),
    filter = useCourseFilter(initialCourse, params)
  const [tab, setTab] = useState(
    ['session', 'history', 'semester'].includes(params?.get('mode'))
      ? params.get('mode')
      : 'session'
  )
  const [query, setQuery] = useState(params?.get('q') || ''),
    [status, setStatus] = useState(
      Object.hasOwn(statusLabel, params?.get('status')) ? params.get('status') : 'all'
    )
  const [from, setFrom] = useState(
      params?.get('from') ??
        `${new Date().getFullYear()}-${String(new Date().getMonth() + 1).padStart(2, '0')}-01`
    ),
    [to, setTo] = useState(params?.get('to') ?? today())
  const [stats, setStats] = useState(null)
  const daily = roster(db, filter.course, filter.date, filter.selected?.id)
  const summary = semesterReport(db, filter.course, from, to)
  const history = db.attendance
    .filter(a => a.courseId === filter.courseId && a.date >= from && a.date <= to)
    .map(a => ({
      ...a,
      status: classifyAttendance(
        a.time,
        filter.course?.schedules.find(s => s.id === a.scheduleId)?.start
      ),
      name: db.students.find(s => s.id === a.studentId)?.name || a.studentId,
    }))
  const source = tab === 'session' ? daily : tab === 'semester' ? summary : history
  const rows = source.filter(
    s =>
      fold(s.name + (s.studentId || s.id)).includes(fold(query)) &&
      (status === 'all' || (tab === 'semester' ? s[status] > 0 : s.status === status))
  )
  const columns =
    tab === 'semester'
      ? [
          { key: 'name', label: 'Sinh viên', render: s => <Person row={s} /> },
          { key: 'ON_TIME', label: 'Đúng giờ' },
          { key: 'LATE', label: 'Muộn' },
          {
            key: 'ABSENT',
            label: 'Vắng',
            render: s => (
              <Badge tone={s.ABSENT >= 2 ? 'danger' : s.ABSENT ? 'warning' : 'neutral'}>
                {s.ABSENT}
              </Badge>
            ),
          },
          {
            key: 'rate',
            label: 'Tỷ lệ có mặt',
            render: s => (s.rate === null ? 'Chưa có buổi' : `${s.rate}%`),
          },
        ]
      : [
          {
            key: 'name',
            label: 'Sinh viên',
            render: s => (
              <span>
                <strong>{s.name}</strong>
                <small className="portal-block-muted">{s.studentId || s.id}</small>
              </span>
            ),
          },
          ...(tab === 'history'
            ? [{ key: 'date', label: 'Ngày', render: s => dateLabel(s.date) }]
            : []),
          { key: 'time', label: 'Giờ', render: s => s.record?.time || s.time || '—' },
          {
            key: 'status',
            label: 'Trạng thái',
            render: s => <Badge tone={statusTone[s.status]}>{statusLabel[s.status]}</Badge>,
          },
        ]
  function exportRows() {
    download(reportCSV(rows, tab, filter.date), `bao-cao-${filter.courseId || 'trong'}-${tab}.csv`)
  }
  const emailParams = new URLSearchParams({
    course: filter.courseId,
    mode: tab,
    date: filter.date,
    schedule: filter.selected?.id || '',
    from,
    to,
    q: query,
    status,
  })
  return (
    <>
      <PageHeader
        title="Lịch sử & báo cáo"
        actions={
          <>
            <Button
              variant="secondary"
              icon={Download}
              disabled={!rows.length}
              onClick={exportRows}
            >
              Xuất CSV đang lọc
            </Button>
            <Button
              disabled={!filter.course || (tab !== 'session' && from > to)}
              onClick={() => go(`email?${emailParams}`)}
            >
              Chuẩn bị email
            </Button>
          </>
        }
      />
      <div className="portal-tabs" role="tablist" aria-label="Loại báo cáo">
        {[
          ['session', 'Theo buổi học'],
          ['history', 'Lịch sử ghi nhận'],
          ['semester', 'Tổng hợp học kỳ'],
        ].map(([value, label]) => (
          <button
            key={value}
            role="tab"
            aria-selected={tab === value}
            onClick={() => {
              setTab(value)
              setStatus('all')
            }}
          >
            {label}
          </button>
        ))}
      </div>
      <Filters filter={filter} includeSession={tab === 'session'} />
      {tab !== 'session' && (
        <div className="portal-filter-grid portal-date-range">
          <Field type="date" label="Từ ngày" value={from} onChange={e => setFrom(e.target.value)} />
          <Field
            type="date"
            label="Đến ngày"
            value={to}
            min={from}
            onChange={e => setTo(e.target.value)}
          />
        </div>
      )}
      {from > to && tab !== 'session' && (
        <Notice tone="danger" title="Khoảng ngày không hợp lệ">
          Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.
        </Notice>
      )}
      <div className="ui-toolbar">
        <SearchField
          placeholder="Tìm mã hoặc tên sinh viên…"
          value={query}
          onChange={e => setQuery(e.target.value)}
        />
        <Field
          as="select"
          label="Trạng thái"
          value={status}
          onChange={e => setStatus(e.target.value)}
          options={[
            { value: 'all', label: 'Tất cả' },
            ...(tab === 'semester'
              ? [
                  { value: 'ON_TIME', label: 'Có buổi đúng giờ' },
                  { value: 'LATE', label: 'Có buổi muộn' },
                  { value: 'ABSENT', label: 'Có buổi vắng' },
                ]
              : Object.entries(statusLabel).map(([value, label]) => ({ value, label }))),
          ]}
        />
      </div>
      <ReportSummary rows={rows} semester={tab === 'semester'} />
      <DataTable
        variant="report"
        caption="Báo cáo điểm danh"
        rows={rows}
        columns={[
          ...columns,
          {
            key: 'actions',
            label: 'Chi tiết',
            render: s => (
              <Button
                variant="quiet"
                onClick={() => setStats(s.studentId || s.id)}
                aria-label={`Thống kê ${s.name}`}
              >
                Thống kê
              </Button>
            ),
          },
        ]}
        empty={
          <EmptyState title="Chưa có dữ liệu phù hợp">
            Kiểm tra môn, buổi học, khoảng ngày hoặc bộ lọc.
          </EmptyState>
        }
      />
      <div className="ui-list-footer">
        <span>{rows.length} kết quả · dữ liệu demo</span>
      </div>
      <details className="portal-help">
        <summary>Cách tính báo cáo</summary>
        <p>
          Đúng giờ: đến hết 15 phút đầu. Tổng hợp học kỳ đếm các ngày có bản ghi điểm danh của môn,
          theo app Android. Vắng từ 2 buổi được cảnh báo. Danh sách buổi học trên Web vẫn hiển thị
          ca dự kiến; server chưa tích hợp.
        </p>
      </details>
      {stats && (
        <StudentStats db={db} course={filter.course} id={stats} onClose={() => setStats(null)} />
      )}
    </>
  )
}

function ReportSummary({ rows, semester = false }) {
  const keys = ['ON_TIME', 'LATE', 'ABSENT']
  const totals = keys.map(key =>
    rows.reduce((sum, row) => sum + (semester ? row[key] || 0 : Number(row.status === key)), 0)
  )
  return (
    <dl
      className="portal-report-summary"
      aria-label={semester ? 'Lượt điểm danh trong học kỳ' : 'Tổng quan điểm danh'}
    >
      {keys.map((key, i) => (
        <div key={key}>
          <dt>{statusLabel[key]}</dt>
          <dd>{totals[i]}</dd>
        </div>
      ))}
    </dl>
  )
}

function StudentStats({ db, course, id, onClose }) {
  const student = db.students.find(s => s.id === id)
  const report = semesterReport(db, course, '1900-01-01', '9999-12-31').find(s => s.id === id)
  const records = db.attendance
    .filter(a => a.courseId === course?.id && a.studentId === id)
    .sort((a, b) => b.date.localeCompare(a.date))
  return (
    <Dialog
      open
      title={`Thống kê ${student?.name || id}`}
      onClose={onClose}
      footer={
        <Button variant="secondary" onClick={onClose}>
          Đóng
        </Button>
      }
    >
      {report && (
        <>
          <ReportSummary rows={[report]} semester />
          <p>{report.total} ngày học có ghi nhận trong môn.</p>
          {report.ABSENT >= 2 && <Notice tone="warning" title={`Đã vắng ${report.ABSENT} buổi`} />}
        </>
      )}
      <DataTable
        caption="Lịch sử sinh viên"
        rows={records}
        columns={[
          { key: 'date', label: 'Ngày', render: r => dateLabel(r.date) },
          { key: 'time', label: 'Giờ ghi nhận' },
        ]}
      />
    </Dialog>
  )
}
