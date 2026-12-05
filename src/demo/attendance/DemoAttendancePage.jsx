import { useEffect, useRef, useState } from 'react'
import { Check, UserCheck } from '../../ui/icons.js'
import SessionContext from '../../ui/SessionContext.jsx'
import {
  Badge,
  Button,
  DataTable,
  EmptyState,
  Field,
  PageHeader,
  SearchField,
} from '../../ui/index.js'
import { useDemo } from '../data/DemoProvider.jsx'
import { useTask } from '../../shared/use-task.js'
import {
  classifyAttendance,
  dateLabel,
  fold,
  localDate,
  roster,
  scheduledOn,
  statusLabel,
  statusTone,
  today,
} from '../data/demo-domain.js'
import { ErrorNotice, FaceFlow, go, Person } from '../components/DemoControls.jsx'
import { useStepFocus } from '../../ui/use-step-focus.js'
import { useCourseFilter, Filters } from './AttendanceFilters.jsx'

export function DemoAttendancePage({ initialCourse, params }) {
  const { db, actor, write, simulate } = useDemo(),
    filter = useCourseFilter(initialCourse, params),
    task = useTask()
  const [query, setQuery] = useState(''),
    [mode, setMode] = useState('list'),
    [code, setCode] = useState(''),
    [studentId, setStudentId] = useState(''),
    [password, setPassword] = useState(''),
    [stage, setStage] = useState('select'),
    [saved, setSaved] = useState(null)
  const [listFilter, setListFilter] = useState('all')
  const rows = roster(db, filter.course, filter.date, filter.selected?.id)
  const selectedStudent = rows.find(s => s.id === studentId)
  const enrolledCount = db.enrollments.filter(row => row.courseId === filter.courseId).length
  // Offer navigation to an existing session; never move saved schedules or reset data.
  const previousSession =
    !filter.selected && filter.course
      ? Array.from({ length: 7 }, (_, index) => {
          const date = new Date(`${filter.date}T12:00:00`)
          date.setDate(date.getDate() - index - 1)
          const value = localDate(date),
            schedule = scheduledOn(filter.course, value)[0]
          return schedule ? { date: value, scheduleId: schedule.id } : null
        }).find(Boolean)
      : null
  const headingRef = useStepFocus(stage),
    listPosition = useRef(0),
    trigger = useRef(null)
  useEffect(() => {
    task.cancel()
    setStage('select')
    setStudentId('')
    setPassword('')
    setSaved(null)
    task.setError('')
  }, [filter.courseId, filter.date, filter.selected?.id]) // Cancel old requests before switching classes.
  const pending = rows.filter(s => !s.record)
  async function credentials(event) {
    event.preventDefault()
    task.run(async signal => {
      const student = rows.find(
        s => s.id === (mode === 'code' ? code.trim().toUpperCase() : studentId)
      )
      if (!student) throw new Error('Sinh viên không thuộc danh sách buổi học này.')
      if (student.record) throw new Error('Sinh viên đã được điểm danh buổi này.')
      if (student.password !== password) throw new Error('Mật khẩu điểm danh demo chưa đúng.')
      if (filter.date > today()) throw new Error('Không thể điểm danh cho ngày tương lai.')
      await simulate(signal)
      setStudentId(student.id)
      setStage('face')
    })
  }
  async function save() {
    const time = new Date().toTimeString().slice(0, 5)
    write({
      type: 'attendance',
      courseId: filter.courseId,
      scheduleId: filter.selected.id,
      studentId,
      date: filter.date,
      time,
      simulated: true,
    })
    setSaved({
      name: selectedStudent.name,
      time,
      status: classifyAttendance(time, filter.selected.start),
    })
    setStage('done')
    setPassword('')
  }
  function select(student) {
    listPosition.current = window.scrollY
    trigger.current = document.activeElement
    task.cancel()
    setMode('list')
    setCode('')
    setStudentId(student.id)
    setPassword('')
    setStage('credentials')
    task.setError('')
  }
  function backToList() {
    task.cancel()
    task.setError('')
    setStage('select')
    setPassword('')
    setMode('list')
    requestAnimationFrame(() => {
      window.scrollTo(0, listPosition.current)
      if (trigger.current?.isConnected) trigger.current.focus({ preventScroll: true })
    })
  }
  if (stage !== 'select')
    return (
      <section className={'server-workflow' + (stage === 'face' ? ' camera-step' : '')}>
        <Button variant="quiet" onClick={backToList}>
          ← Danh sách lớp
        </Button>
        <h1 ref={headingRef} tabIndex={-1}>
          {stage === 'face'
            ? 'Xác thực khuôn mặt'
            : stage === 'done'
              ? 'Kết quả điểm danh'
              : 'Thông tin điểm danh'}
        </h1>
        <div className="server-person-context">
          <strong>{selectedStudent?.name || 'Nhập mã sinh viên'}</strong>
          <span>
            {filter.courseId} · {dateLabel(filter.date)} · {filter.selected?.start}–
            {filter.selected?.end}
          </span>
        </div>
        {stage === 'face' && selectedStudent ? (
          <FaceFlow
            key={`${filter.courseId}-${studentId}`}
            onComplete={save}
            onCancel={() => setStage('credentials')}
          />
        ) : stage === 'done' && saved ? (
          <section className="portal-result">
            <UserCheck size={32} />
            <h2>Đã ghi nhận điểm danh demo</h2>
            <p>
              {saved.name} · {saved.time}
            </p>
            <Badge tone={statusTone[saved.status]}>{statusLabel[saved.status]}</Badge>
            <p>Kết quả giả lập, lưu tại trình duyệt.</p>
            <div className="ui-actions">
              <Button
                onClick={() => {
                  const next = pending[0]
                  if (next) select(next)
                  else backToList()
                }}
              >
                {pending.length ? 'Sinh viên tiếp theo' : 'Về danh sách lớp'}
              </Button>
              <Button
                variant="secondary"
                onClick={() =>
                  go(
                    `reports?${new URLSearchParams({ course: filter.courseId, date: filter.date, schedule: filter.selected.id })}`
                  )
                }
              >
                Xem báo cáo
              </Button>
            </div>
          </section>
        ) : (
          <form onSubmit={credentials} className="portal-form">
            {mode === 'code' && (
              <Field
                label="Mã sinh viên"
                value={code}
                onChange={e => setCode(e.target.value)}
                required
              />
            )}
            <Field
              label="Mật khẩu điểm danh"
              type="password"
              value={password}
              onChange={e => setPassword(e.target.value)}
              required
              hint="Sinh viên mẫu dùng 123456."
            />
            <ErrorNotice error={task.error} />
            <div className="ui-actions">
              <Button type="submit" busy={task.busy}>
                Tiếp tục đến camera
              </Button>
              <Button variant="secondary" onClick={backToList}>
                Hủy
              </Button>
            </div>
          </form>
        )}
      </section>
    )
  return (
    <div className="attendance-workspace">
      <PageHeader
        title="Điểm danh"
        actions={
          <Button
            variant="quiet"
            onClick={() => {
              listPosition.current = window.scrollY
              trigger.current = document.activeElement
              task.cancel()
              setMode('code')
              setCode('')
              setStudentId('')
              setPassword('')
              setStage('credentials')
              task.setError('')
            }}
            disabled={!filter.selected}
          >
            Nhập mã sinh viên
          </Button>
        }
      />
      <SessionContext
        title={filter.course?.name}
        subtitle={[
          filter.courseId,
          dateLabel(filter.date),
          filter.selected ? `${filter.selected.start}–${filter.selected.end}` : 'Không có ca học',
        ]
          .filter(Boolean)
          .join(' · ')}
      >
        <Filters filter={filter} />
      </SessionContext>
      {!filter.selected ? (
        <EmptyState
          title={filter.course ? 'Không có ca học ngày này' : 'Chọn môn học để điểm danh'}
          action={
            filter.course && (
              <div className="ui-actions">
                {previousSession && (
                  <Button
                    onClick={() => {
                      filter.setDate(previousSession.date)
                      filter.setScheduleId(previousSession.scheduleId)
                    }}
                  >
                    Xem buổi {dateLabel(previousSession.date)}
                  </Button>
                )}
                <Button variant="secondary" onClick={() => go(`courses/${filter.courseId}`)}>
                  Xem lịch môn học
                </Button>
              </div>
            )
          }
        >
          {filter.course
            ? `Môn có ${enrolledCount} sinh viên đã ghi danh. Chọn Đổi để xem ngày và ca khác.`
            : 'Chọn Đổi để mở danh sách môn học.'}
        </EmptyState>
      ) : (
        <>
          <div className="attendance-progress">
            <span>
              <strong>
                {rows.length - pending.length}/{rows.length}
              </strong>{' '}
              đã ghi nhận
            </span>
            <span>{pending.length} còn lại</span>
            <progress
              max={rows.length || 1}
              value={rows.length - pending.length}
              aria-label="Tiến độ điểm danh"
            />
          </div>
          <div className="attendance-list-controls">
            <SearchField
              placeholder="Tìm tên hoặc mã sinh viên"
              value={query}
              onChange={e => setQuery(e.target.value)}
            />
            <div className="attendance-status-filters" aria-label="Lọc danh sách điểm danh">
              {[
                ['all', `Tất cả (${rows.length})`],
                ['pending', `Chưa ghi nhận (${pending.length})`],
                ['done', `Đã ghi nhận (${rows.length - pending.length})`],
              ].map(([value, label]) => (
                <button
                  type="button"
                  key={value}
                  aria-pressed={listFilter === value}
                  onClick={() => setListFilter(value)}
                >
                  {label}
                </button>
              ))}
            </div>
          </div>
          <DataTable
            variant="attendance-list attendance-roster"
            caption="Danh sách điểm danh"
            rows={rows.filter(
              s =>
                fold(s.name + s.id).includes(fold(query)) &&
                (listFilter === 'all' || (listFilter === 'done' ? !!s.record : !s.record))
            )}
            columns={[
              { key: 'name', label: 'Sinh viên', render: s => <Person row={s} /> },
              {
                key: 'status',
                label: 'Trạng thái',
                render: s => <Badge tone={statusTone[s.status]}>{statusLabel[s.status]}</Badge>,
              },
              {
                key: 'actions',
                label: 'Thao tác',
                render: s =>
                  s.record ? (
                    <span className="attendance-receipt">
                      <Check size={16} />
                      <span>
                        <span>Đã ghi nhận</span>
                        <time>{s.record.time}</time>
                      </span>
                    </span>
                  ) : (
                    <Button
                      variant="secondary"
                      disabled={filter.date > today()}
                      onClick={() => select(s)}
                    >
                      Điểm danh
                    </Button>
                  ),
              },
            ]}
          />
        </>
      )}
    </div>
  )
}
