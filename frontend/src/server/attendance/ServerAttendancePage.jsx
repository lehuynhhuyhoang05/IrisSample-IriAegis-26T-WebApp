import { cameraDiagnosticsEnabled } from '../../ui/development.js'
import { attendanceBody } from '../api/api-contract.js'
import { SubjectPicker } from '../catalog/SubjectPicker.jsx'
import { useEffect, useRef, useState } from 'react'
import {
  Badge,
  Button,
  DataTable,
  EmptyState,
  Field,
  PageHeader,
  SearchField,
} from '../../ui/index.js'
import CameraCapture from '../../camera/CameraCapture.jsx'
import { appendLivenessChallenge } from '../../liveness/liveness-api.js'
import { useTask } from '../../shared/use-task.js'
import { today } from '../api/dates.js'

import { useServer } from '../auth/ServerSessionProvider.jsx'
import { useAllServerPages } from '../api/use-all-server-pages.js'
import { useServerResource } from '../api/use-server-resource.js'
import { useStepFocus } from '../../ui/use-step-focus.js'
import { queryString, unwrap } from '../api/api-client.js'
import { Pager, RequestError, ResourceState } from '../components/ServerResourceControls.jsx'
import SessionContext from '../../ui/SessionContext.jsx'
import { StudentPhotoDialog } from '../catalog/StudentPhotoDialog.jsx'
import { ClassroomSessionPanel } from './ClassroomSessionPanel.jsx'

function methodLabel(method) {
  if (method === 'KIOSK_FACE') return 'Kiosk AI'
  if (method === 'QR_FACE') return 'QR + Khuôn mặt'
  if (method === 'FACE_LIVENESS') return 'Khuôn mặt 1:1'
  return 'Thủ công'
}

function personInitials(name, fallback) {
  const parts = String(name || fallback || '?')
    .trim()
    .split(/\s+/)
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase()
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase()
}

export function ServerAttendancePage({ params }) {
  const [course, setCourse] = useState(params.get('course') || ''),
    [date, setDate] = useState(today()),
    [query, setQuery] = useState(''),
    [search, setSearch] = useState(''),
    [offset, setOffset] = useState(0)
  const [selected, setSelected] = useState(null)
  const [enrollingId, setEnrollingId] = useState(null)
  const opener = useRef(null),
    workflowHash = useRef(''),
    restoreFocus = useRef(false),
    listHeading = useRef(null)
  const students = useServerResource(
    course
      ? `/subjects/${encodeURIComponent(course)}/students` +
          queryString({ q: search, limit: 25, offset })
      : null
  )
  const subject = useServerResource(course ? `/subjects/${encodeURIComponent(course)}` : null)
  const receipts = useAllServerPages(
    course && date ? '/attendance' + queryString({ subject_id: course, date }) : null,
    'checkin_id'
  )
  const subjectName = subject.data ? unwrap(subject.data, 'subject')?.subject_name : ''
  const checked = new Map((receipts.data?.items || []).map(row => [row.student_id, row]))
  function restoreList() {
    restoreFocus.current = 'waiting'
    setSelected(null)
    receipts.reload()
  }
  useEffect(() => {
    if (!restoreFocus.current || selected) return
    if (receipts.loading) {
      restoreFocus.current = 'ready'
      return
    }
    if (restoreFocus.current !== 'ready') return
    // Wait for WebKit to commit visibility/history restoration before focusing.
    const frame = requestAnimationFrame(() => {
      restoreFocus.current = false
      const target =
        opener.current?.isConnected && !opener.current.disabled
          ? opener.current
          : listHeading.current
      target?.focus({ preventScroll: true })
      target?.scrollIntoView({ block: 'center' })
    })
    return () => cancelAnimationFrame(frame)
  }, [selected, receipts.loading])
  useEffect(() => {
    const onPop = () => {
      if (window.location.hash !== workflowHash.current) return
      const entry = window.history.state?.aegisAttendance
      if (entry) setSelected(entry)
      else restoreList()
    }
    window.addEventListener('popstate', onPop)
    return () => window.removeEventListener('popstate', onPop)
  }, [])
  function choose(row, event) {
    opener.current = event.currentTarget
    workflowHash.current = window.location.hash
    window.history.pushState(
      {
        aegisAttendance: {
          student_id: row.student_id,
          full_name: row.full_name,
          has_face_template: row.has_face_template,
        },
      },
      '',
      window.location.href
    )
    setSelected(row)
  }
  function leave() {
    if (window.history.state?.aegisAttendance) window.history.back()
    else restoreList()
  }
  return (
    <>
      <div className="attendance-workspace" hidden={!!selected}>
        <div ref={listHeading} tabIndex={-1}>
          <PageHeader title="Điểm danh" />
        </div>
        <SessionContext
          title={subjectName || course || 'Chọn môn học'}
          subtitle={course ? `${course} · ${date.split('-').reverse().join('/')}` : ''}
        >
          <SubjectPicker
            value={course}
            onChange={value => {
              setCourse(value)
              setOffset(0)
              setSearch('')
              setQuery('')
            }}
          />
          <Field
            type="date"
            label="Ngày điểm danh"
            value={date}
            onChange={e => setDate(e.target.value)}
          />
        </SessionContext>
        {course ? (
          <div className="attendance-grid">
            <div className="attendance-roster-col">
              <form
                className="server-search"
                onSubmit={e => {
                  e.preventDefault()
                  setSearch(query)
                  setOffset(0)
                }}
              >
                <SearchField
                  placeholder="Tìm sinh viên trong môn…"
                  value={query}
                  onChange={e => setQuery(e.target.value)}
                />
                <Button type="submit" variant="secondary">
                  Tìm kiếm
                </Button>
              </form>
              <RequestError error={receipts.error} />
              {receipts.error && (
                <Button variant="quiet" onClick={receipts.reload}>
                  Tải lại lượt đã ghi nhận
                </Button>
              )}
              <ResourceState resource={students}>
                {data => {
                  const total = data.total ?? data.items?.length ?? 0
                  const pct =
                    total > 0 ? Math.min(100, Math.round((checked.size / total) * 100)) : 0
                  return (
                    <>
                      <div className="attendance-progress-wrap">
                        <div className="attendance-progress-head">
                          <p className="attendance-count" style={{ margin: 0 }}>
                            {total} sinh viên trong môn
                            {receipts.loading
                              ? ' · Đang tải lượt đã ghi nhận…'
                              : receipts.data
                                ? ` · ${checked.size} đã ghi nhận`
                                : ''}
                          </p>
                          {receipts.data && total > 0 && (
                            <span className="attendance-pct">{pct}%</span>
                          )}
                        </div>
                        {receipts.data && total > 0 && (
                          <div className="attendance-progress-bar" aria-hidden="true">
                            <div style={{ width: `${pct}%` }} />
                          </div>
                        )}
                      </div>
                      <DataTable
                        rowKey="student_id"
                        caption="Danh sách điểm danh"
                        variant="attendance-list attendance-roster"
                        rows={data.items || []}
                        columns={[
                          {
                            key: 'full_name',
                            label: 'Sinh viên',
                            render: row => (
                              <span className="attendance-person">
                                <span className="attendance-avatar" aria-hidden="true">
                                  {personInitials(row.full_name, row.student_id)}
                                </span>
                                <span>
                                  <strong>{row.full_name || row.student_id}</strong>
                                  <small className="portal-block-muted">
                                    {row.student_id}
                                    {row.has_face_template === true
                                      ? ' · Đã đăng ký khuôn mặt'
                                      : row.has_face_template === false
                                        ? ' · Chưa đăng ký khuôn mặt'
                                        : ''}
                                  </small>
                                </span>
                              </span>
                            ),
                          },
                          {
                            key: 'actions',
                            label: 'Trạng thái',
                            render: row =>
                              checked.has(row.student_id) ? (
                                <span
                                  className={
                                    'attendance-receipt' +
                                    (checked.get(row.student_id).attendance_status === 'LATE'
                                      ? ' is-late'
                                      : '')
                                  }
                                >
                                  <span>
                                    {checked.get(row.student_id).attendance_status === 'LATE'
                                      ? 'Đi muộn'
                                      : 'Đã ghi nhận'}
                                    <time>
                                      {checked.get(row.student_id).checkin_time || '—'} ·{' '}
                                      {methodLabel(checked.get(row.student_id).verification_method)}
                                    </time>
                                  </span>
                                </span>
                              ) : (
                                <div className="ui-actions">
                                  {row.has_face_template === false && (
                                    <Button
                                      variant="quiet"
                                      onClick={() => setEnrollingId(row.student_id)}
                                    >
                                      Đăng ký mặt
                                    </Button>
                                  )}
                                  <Button
                                    variant="secondary"
                                    disabled={!date || receipts.loading || !!receipts.error}
                                    onClick={event => choose(row, event)}
                                  >
                                    Điểm danh
                                  </Button>
                                </div>
                              ),
                          },
                        ]}
                        empty={
                          <EmptyState
                            title="Chưa có sinh viên phù hợp"
                            action={
                              <a href={`#/app/courses/${encodeURIComponent(course)}`}>
                                Mở danh sách ghi danh
                              </a>
                            }
                          />
                        }
                      />
                      <Pager total={data.total} offset={offset} onChange={setOffset} />
                    </>
                  )
                }}
              </ResourceState>
            </div>
            <aside className="attendance-session-col">
              <ClassroomSessionPanel
                course={course}
                onCheckinRecorded={() => {
                  receipts.reload()
                  students.reload()
                }}
              />
            </aside>
          </div>
        ) : (
          <section className="server-card">
            <h2>Chọn môn học để bắt đầu điểm danh</h2>
            <p className="ui-hint" style={{ marginBottom: 14 }}>
              Chọn lớp phụ trách bên dưới để mở phiên QR động, Kiosk 1:N hoặc điểm danh từng sinh
              viên.
            </p>
            <SubjectPicker
              value={course}
              onChange={value => {
                setCourse(value)
                setOffset(0)
                setSearch('')
                setQuery('')
              }}
            />
          </section>
        )}
      </div>
      {selected && (
        <AttendanceStep
          student={selected}
          course={course}
          date={date}
          onEnrolled={() => {
            setSelected(curr => (curr ? { ...curr, has_face_template: true } : curr))
            students.reload()
          }}
          onBack={leave}
        />
      )}
      {enrollingId && (
        <StudentPhotoDialog
          id={enrollingId}
          onClose={() => {
            setEnrollingId(null)
            students.reload()
          }}
        />
      )}
    </>
  )
}

function AttendanceStep({ student, course, date, onEnrolled, onBack }) {
  const diagnostics = cameraDiagnosticsEnabled()
  const { api, actor } = useServer(),
    task = useTask()
  const [step, setStep] = useState('review'),
    [result, setResult] = useState(null),
    [photo, setPhoto] = useState(null),
    [confirmed, setConfirmed] = useState(false),
    [enrollingFace, setEnrollingFace] = useState(false)
  const [livenessEvidence, setLivenessEvidence] = useState(null),
    [biometricMeta, setBiometricMeta] = useState(null)
  const focus = useStepFocus(step),
    attempt = useRef(null)
  const attemptKey = `aegis.pending-checkin:${api.baseURL}:${actor.admin_id}:${course}:${student.student_id}:${date}`
  function record() {
    task.run(async signal => {
      // Freeze the payload as well as UUID. Timeout/retry must not create another check-in.
      if (!attempt.current) {
        try {
          const pending = JSON.parse(sessionStorage.getItem(attemptKey) || 'null')
          if (
            pending?.uuid &&
            pending.student_id === student.student_id &&
            pending.subject_id === course &&
            pending.checkin_date === date
          )
            attempt.current = pending
        } catch {
          /* No resumable request. */
        }
        attempt.current ||= {
          student_id: student.student_id,
          subject_id: course,
          checkin_date: date,
          checkin_time: new Date().toTimeString().slice(0, 8),
          uuid: crypto.randomUUID(),
        }
        try {
          sessionStorage.setItem(attemptKey, JSON.stringify(attempt.current))
        } catch {
          /* Retry remains stable while the screen is mounted. */
        }
      }
      const response = await api.request('/attendance', {
        method: 'POST',
        body: attendanceBody(attempt.current),
        signal,
      })
      const checkin = unwrap(response, 'checkin')
      if (checkin.student_id !== student.student_id || checkin.subject_id !== course)
        throw new Error('Server chưa trả bản ghi điểm danh. Giữ nguyên mã yêu cầu khi thử lại.')
      try {
        sessionStorage.removeItem(attemptKey)
      } catch {
        /* Server receipt is authoritative. */
      }
      setBiometricMeta(null)
      setResult(checkin)
      setStep('done')
    })
  }
  function verifyBiometric() {
    task.run(async signal => {
      const session = await api.request('/attendance/verify-session', {
        method: 'POST',
        body: { student_id: student.student_id, subject_id: course, checkin_date: date },
        signal,
      })
      const blob = await (await fetch(photo)).blob()
      const form = new FormData()
      form.set('file', blob, blob.type === 'image/png' ? 'face.png' : 'face.jpg')
      appendLivenessChallenge(form, livenessEvidence?.web_liveness?.challenge)
      const verified = await api.request(
        `/attendance/verify?session_id=${encodeURIComponent(session.session_id)}`,
        {
          method: 'POST',
          body: form,
          signal,
        }
      )
      const checkin = verified?.checkin || unwrap(verified, 'checkin')
      try {
        sessionStorage.removeItem(attemptKey)
      } catch {
        /* Biometric receipt supersedes manual draft. */
      }
      setBiometricMeta(verified)
      setResult(checkin)
      setStep('done')
    })
  }
  return (
    <section className={'server-workflow' + (step === 'camera' ? ' camera-step' : '')}>
      <Button variant="quiet" disabled={task.busy} onClick={onBack}>
        ← Danh sách lớp
      </Button>
      <h1 ref={focus} tabIndex={-1}>
        {step === 'done'
          ? 'Đã ghi nhận điểm danh'
          : step === 'camera'
            ? 'Chụp ảnh khuôn mặt'
            : 'Xác nhận điểm danh'}
      </h1>
      <div className="server-person-context">
        <strong>{student.full_name || student.student_id}</strong>
        <span>
          {student.student_id} · {course} · {date.split('-').reverse().join('/')}
        </span>
      </div>
      {step === 'camera' ? (
        <>
          <CameraCapture
            embedded
            livenessRequired
            onCapture={(image, evidence) => {
              setPhoto(image)
              setLivenessEvidence(evidence)
              setConfirmed(false)
              setStep('review')
            }}
          />
          <Button variant="quiet" onClick={() => setStep('review')}>
            Hủy chụp
          </Button>
        </>
      ) : step === 'done' ? (
        <>
          <Badge tone="success">
            {biometricMeta
              ? `Đã xác thực khuôn mặt 1:1 (${Math.round((biometricMeta.face_confidence ?? biometricMeta.face_similarity ?? 0) * 100)}%)`
              : 'Server đã xác nhận'}
          </Badge>
          <dl className="server-details">
            <div>
              <dt>Ngày</dt>
              <dd>{result.checkin_date || date}</dd>
            </div>
            <div>
              <dt>Giờ ghi nhận</dt>
              <dd>{result.checkin_time || '—'}</dd>
            </div>
            <div>
              <dt>Phương thức</dt>
              <dd>
                {result.verification_method === 'FACE_LIVENESS' || biometricMeta
                  ? 'Xác thực khuôn mặt + Liveness'
                  : 'Giảng viên xác nhận thủ công'}
              </dd>
            </div>
          </dl>
          <div className="ui-actions">
            <Button onClick={onBack}>Điểm danh sinh viên khác</Button>
            <a href={`#/app/reports?course=${encodeURIComponent(course)}&date=${date}`}>
              Xem lịch sử
            </a>
          </div>
        </>
      ) : (
        <>
          <RequestError error={task.error} />
          <div className="attendance-method-card">
            <div className="attendance-method-head">
              <h2>Xác thực khuôn mặt 1:1</h2>
              <Badge tone={student.has_face_template === false ? 'warning' : 'success'}>
                {student.has_face_template === false ? 'Chưa có khuôn mặt' : 'Sẵn sàng AI'}
              </Badge>
            </div>
            <p className="ui-hint">
              {student.has_face_template === false
                ? 'Sinh viên chưa đăng ký khuôn mặt. Đăng ký ngay tại đây hoặc dùng điểm danh thủ công bên dưới.'
                : 'Chụp ảnh trực tiếp để xác minh người thật và đối sánh khuôn mặt trên server.'}
            </p>
            {photo && (
              <img
                className="server-photo"
                src={photo}
                alt="Ảnh vừa chụp, đang giữ trên thiết bị"
              />
            )}
            <div className="ui-actions">
              {student.has_face_template === false && (
                <Button onClick={() => setEnrollingFace(true)}>Đăng ký khuôn mặt ngay</Button>
              )}
              <Button variant="secondary" disabled={task.busy} onClick={() => setStep('camera')}>
                {photo ? 'Chụp lại và kiểm tra liveness' : 'Chụp ảnh và kiểm tra liveness'}
              </Button>
              {photo && livenessEvidence?.is_real && student.has_face_template !== false && (
                <Button busy={task.busy} onClick={verifyBiometric}>
                  Xác minh khuôn mặt 1:1 & ghi nhận
                </Button>
              )}
            </div>
            {livenessEvidence?.is_real && (
              <p className="ui-hint">Ảnh đã qua kiểm tra người thật.</p>
            )}
            {diagnostics && livenessEvidence && (
              <details className="portal-camera-tools">
                <summary>Thông tin tích hợp</summary>
                <p>
                  Liveness: {livenessEvidence.result} · Điểm {livenessEvidence.real_score}. Bấm Xác
                  minh khuôn mặt 1:1 để server kiểm tra phiên và đối sánh.
                </p>
              </details>
            )}
          </div>

          <div className="attendance-method-card is-manual">
            <h2>Điểm danh thủ công (dự phòng)</h2>
            <p className="ui-hint">
              Dùng khi sinh viên không có camera hoặc cần giảng viên xác nhận trực tiếp.
            </p>
            <label className="portal-check server-consent">
              <input
                type="checkbox"
                checked={confirmed}
                disabled={task.busy}
                onChange={e => setConfirmed(e.target.checked)}
              />
              Tôi xác nhận sinh viên có mặt và ghi nhận thủ công.
            </label>
            <div className="ui-actions">
              <Button disabled={!confirmed} busy={task.busy} onClick={record}>
                {task.error ? 'Thử gửi lại cùng yêu cầu' : 'Ghi nhận lên server'}
              </Button>
            </div>
            {diagnostics && attempt.current && (
              <p className="ui-hint">Mã yêu cầu: {attempt.current.uuid}</p>
            )}
          </div>

          {enrollingFace && (
            <StudentPhotoDialog
              id={student.student_id}
              onClose={() => {
                setEnrollingFace(false)
                onEnrolled?.()
              }}
            />
          )}
        </>
      )}
    </section>
  )
}
