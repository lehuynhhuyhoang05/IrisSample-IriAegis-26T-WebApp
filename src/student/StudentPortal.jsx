import { useEffect, useState } from 'react'
import { Badge, Button, Field, Notice } from '../ui/index.js'
import CameraCapture from '../camera/CameraCapture.jsx'
import { appendLivenessChallenge } from '../liveness/liveness-api.js'
import logo from '../assets/android/ic_app_logo.png'
import { useTask } from '../shared/use-task.js'
import { readStudentSession, saveStudentSession, studentRequest } from './student-api.js'
import './student.css'

function initials(name, fallback) {
  const parts = (name || fallback || 'SV').trim().split(/\s+/)
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase()
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase()
}

export default function StudentPortal() {
  const [session, setSession] = useState(() => readStudentSession())
  const [dashboard, setDashboard] = useState(null)
  const [history, setHistory] = useState([])
  const [tab, setTab] = useState('home') // 'home' | 'history' | 'face'
  const [capturing, setCapturing] = useState(false)
  const [feedback, setFeedback] = useState('')
  const [loginNotice, setLoginNotice] = useState('')
  const task = useTask()

  useEffect(() => {
    document.title = 'IriAegis — Cổng Sinh viên'
  }, [])

  async function loadData(activeSession) {
    if (!activeSession?.access_token) return
    try {
      const [me, hist] = await Promise.all([
        studentRequest('/student/me', { token: activeSession.access_token }),
        studentRequest('/student/attendance', { token: activeSession.access_token }),
      ])
      setDashboard(me)
      setHistory(hist?.items || [])
      saveStudentSession({ ...activeSession, student: me.student })
    } catch (err) {
      if (err.status === 401) {
        saveStudentSession(null)
        setSession(null)
        setDashboard(null)
      } else {
        task.setError(err.message)
      }
    }
  }

  useEffect(() => {
    if (session?.access_token) loadData(session)
  }, [session?.access_token])

  if (!session?.access_token) {
    return (
      <StudentLogin
        notice={loginNotice}
        onSuccess={loggedIn => {
          setLoginNotice('')
          saveStudentSession(loggedIn)
          setSession(loggedIn)
        }}
      />
    )
  }

  const student = dashboard?.student || session.student
  const courses = dashboard?.courses || []
  const pendingSessionCourse = courses.find(
    c => c.active_session_id && !c.checked_in_active_session
  )
  const qrHref = pendingSessionCourse
    ? `#/checkin?s=${encodeURIComponent(pendingSessionCourse.active_session_id)}`
    : '#/checkin'
  const avgRate =
    courses.length > 0
      ? Math.round(
          (courses.reduce((sum, c) => sum + (c.attendance_rate ?? 1), 0) / courses.length) * 100
        )
      : 100

  async function enrollSelfFace(imageDataUrl, evidence) {
    task.run(async signal => {
      setFeedback('')
      const blob = await (await fetch(imageDataUrl)).blob()
      const form = new FormData()
      form.set('file', blob, blob.type === 'image/png' ? 'self.png' : 'self.jpg')
      appendLivenessChallenge(form, evidence?.web_liveness?.challenge)
      const res = await studentRequest('/student/face', {
        method: 'POST',
        body: form,
        token: session.access_token,
        signal,
      })
      setCapturing(false)
      setFeedback(res.message || 'Đã đăng ký khuôn mặt thành công.')
      await loadData(session)
    })
  }

  async function logout() {
    try {
      await studentRequest('/student/auth/logout', {
        method: 'POST',
        token: session.access_token,
      })
    } catch {
      /* Clear local session regardless. */
    }
    saveStudentSession(null)
    setSession(null)
    setDashboard(null)
  }

  return (
    <div className="aegis-ui student-shell">
      <header className="student-topbar">
        <div className="student-topbar-inner">
          <a className="student-brand" href="#/student">
            <img src={logo} alt="" />
            <span>IriAegis · Sinh viên</span>
          </a>
          <div className="student-top-actions">
            <span className="student-avatar" aria-hidden="true">
              {initials(student?.full_name, student?.student_id)}
            </span>
            <div className="student-user-meta">
              <span className="student-user-name">{student?.full_name || student?.student_id}</span>
              <span className="student-user-id">{student?.student_id}</span>
            </div>
            <Button variant="quiet" onClick={logout}>
              Đăng xuất
            </Button>
          </div>
        </div>
      </header>

      <div className="student-tabs-wrap">
        <nav className="student-tabs" aria-label="Điều hướng sinh viên">
          <button
            type="button"
            className={tab === 'home' ? 'is-active' : ''}
            onClick={() => setTab('home')}
          >
            Lớp học
          </button>
          <button
            type="button"
            className={tab === 'history' ? 'is-active' : ''}
            onClick={() => setTab('history')}
          >
            Lịch sử ({history.length})
          </button>
          <button
            type="button"
            className={tab === 'face' ? 'is-active' : ''}
            onClick={() => setTab('face')}
          >
            Khuôn mặt
          </button>
        </nav>
      </div>

      <main className="student-main">
        {task.error && <Notice tone="danger">{task.error}</Notice>}
        {feedback && <Notice tone="success">{feedback}</Notice>}

        {tab === 'home' && (
          <>
            <section className="student-hero">
              <div className="student-hero-top">
                <div>
                  <h1>Xin chào, {student?.full_name || student?.student_id}</h1>
                  <p className="ui-hint">
                    MSSV: <strong>{student?.student_id}</strong>
                    {student?.email ? ` · ${student.email}` : ''}
                  </p>
                </div>
                <a
                  className={
                    'student-link-btn' +
                    (student && !student.has_face_template ? ' is-secondary' : '')
                  }
                  href={qrHref}
                >
                  Nhập mã QR điểm danh
                </a>
              </div>

              <div className="student-stats-grid">
                <div className="student-stat-box">
                  <span>Môn học đang ghi danh</span>
                  <strong>{courses.length}</strong>
                </div>
                <div className="student-stat-box">
                  <span>Chuyên cần trung bình</span>
                  <strong>{avgRate}%</strong>
                </div>
                <div className="student-stat-box">
                  <span>Dữ liệu khuôn mặt</span>
                  <div>
                    <Badge tone={student?.has_face_template ? 'success' : 'warning'}>
                      {student?.face_locked
                        ? 'Đã đăng ký · Khóa'
                        : student?.has_face_template
                          ? 'Đã đăng ký'
                          : 'Chưa đăng ký'}
                    </Badge>
                  </div>
                </div>
              </div>
            </section>

            {student && !student.has_face_template && (
              <section className="student-card student-alert-card">
                <div>
                  <strong>Bạn chưa đăng ký khuôn mặt</strong>
                  <p className="ui-hint">
                    Đăng ký 1 lần trực tiếp qua camera để dùng Kiosk và điểm danh QR trong 3 giây.
                  </p>
                </div>
                <Button onClick={() => setTab('face')}>Đăng ký khuôn mặt ngay</Button>
              </section>
            )}

            <h2 className="student-section-title">Các môn học của bạn</h2>
            <section className="student-course-grid">
              {courses.length === 0 ? (
                <div className="student-card">
                  <p className="ui-hint">Bạn chưa được ghi danh vào môn học nào.</p>
                </div>
              ) : (
                courses.map(course => {
                  const pct = Math.round((course.attendance_rate || 0) * 100)
                  const warning = course.total_sessions > 0 && pct < 80
                  return (
                    <article key={course.subject_id} className="student-card">
                      <div className="student-row-between">
                        <div>
                          <h3>{course.subject_name}</h3>
                          <p className="ui-hint">
                            {course.subject_id}
                            {course.time_slot ? ` · ${course.time_slot}` : ''}
                          </p>
                        </div>
                        <Badge tone={warning ? 'danger' : 'success'}>{pct}%</Badge>
                      </div>
                      <div
                        className={'student-progress-bar' + (warning ? ' is-danger' : '')}
                        aria-hidden="true"
                      >
                        <div style={{ width: `${pct}%` }} />
                      </div>
                      <p className="ui-hint">
                        Có mặt <strong>{course.present_count}</strong> / {course.total_sessions}{' '}
                        buổi
                        {course.late_count > 0 ? ` (${course.late_count} lần đi muộn)` : ''}
                        {warning ? ' · Cảnh báo chuyên cần thấp' : ''}
                      </p>
                      {course.active_session_id &&
                        (course.checked_in_active_session ? (
                          <div>
                            <Badge tone="success">Đã điểm danh phiên hôm nay</Badge>
                          </div>
                        ) : (
                          <a
                            className="student-link-btn"
                            href={`#/checkin?s=${encodeURIComponent(course.active_session_id)}`}
                          >
                            Phiên đang mở · Điểm danh ngay →
                          </a>
                        ))}
                    </article>
                  )
                })
              )}
            </section>
          </>
        )}

        {tab === 'history' && (
          <section className="student-card">
            <h2>Lịch sử điểm danh ({history.length})</h2>
            {history.length === 0 ? (
              <p className="ui-hint">Chưa có lượt điểm danh nào được ghi nhận.</p>
            ) : (
              <ul className="student-history-list">
                {history.map(item => (
                  <li key={item.checkin_id}>
                    <div>
                      <strong>{item.subject_name}</strong>
                      <small>
                        {item.subject_id} · {item.checkin_date} · {item.checkin_time}
                      </small>
                    </div>
                    <div className="student-history-badges">
                      <Badge tone={item.attendance_status === 'LATE' ? 'warning' : 'success'}>
                        {item.attendance_status === 'LATE' ? 'Đi muộn' : 'Đúng giờ'}
                      </Badge>
                      <small className="ui-hint">
                        {item.verification_method === 'KIOSK_FACE'
                          ? 'Kiosk AI'
                          : item.verification_method === 'QR_FACE'
                            ? 'QR + Khuôn mặt'
                            : item.verification_method === 'FACE_LIVENESS'
                              ? 'Khuôn mặt 1:1'
                              : 'Thủ công'}
                      </small>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </section>
        )}

        {tab === 'face' && (
          <>
            <section className="student-card">
              <h2>Dữ liệu khuôn mặt</h2>
              {student?.face_locked ? (
                <>
                  <Badge tone="success">Đã đăng ký và khóa an toàn</Badge>
                  <p className="ui-hint">
                    Khuôn mặt của bạn đã được khóa sau lần tự đăng ký đầu tiên để chống thay đổi hộ.
                    Nếu cần cập nhật lại, hãy nhờ giảng viên bấm mở khóa trên trang quản lý.
                  </p>
                </>
              ) : capturing ? (
                <>
                  <p className="ui-hint">
                    Thực hiện kiểm tra người thật trực tiếp trước camera để đăng ký dữ liệu khuôn
                    mặt chính thức.
                  </p>
                  <CameraCapture
                    embedded
                    livenessRequired
                    onCapture={(image, evidence) => enrollSelfFace(image, evidence)}
                  />
                  <Button variant="quiet" disabled={task.busy} onClick={() => setCapturing(false)}>
                    Hủy chụp
                  </Button>
                </>
              ) : (
                <>
                  <p className="ui-hint">
                    {student?.has_face_template
                      ? 'Giảng viên đã mở khóa cho phép bạn đăng ký lại khuôn mặt mới.'
                      : 'Chụp trực tiếp bằng camera để đăng ký khuôn mặt cho điểm danh Kiosk và QR.'}
                  </p>
                  <div className="ui-actions">
                    <Button busy={task.busy} onClick={() => setCapturing(true)}>
                      Mở camera đăng ký khuôn mặt
                    </Button>
                  </div>
                </>
              )}
            </section>

            <StudentPasswordCard
              token={session.access_token}
              onPasswordChanged={() => {
                saveStudentSession(null)
                setSession(null)
                setDashboard(null)
                setLoginNotice('Đã đổi mật khẩu và đăng xuất mọi phiên cũ. Vui lòng đăng nhập lại.')
              }}
            />
          </>
        )}
      </main>
    </div>
  )
}

function StudentLogin({ notice, onSuccess }) {
  const [identifier, setIdentifier] = useState('')
  const [password, setPassword] = useState('')
  const task = useTask()

  return (
    <div className="aegis-ui portal-auth">
      <main className="portal-auth-main">
        <div className="portal-auth-form">
          <a className="portal-auth-brand" href="#/student">
            <img src={logo} alt="" />
            IriAegis
          </a>
          <div className="auth-role-switch" role="tablist" aria-label="Chọn cổng đăng nhập">
            <a href="#/app/login" role="tab" aria-selected="false">
              Giảng viên / Admin
            </a>
            <a href="#/student" role="tab" aria-selected="true" className="is-active">
              Sinh viên
            </a>
          </div>
          <h1>Đăng nhập Sinh viên</h1>
          {notice && <Notice tone="success">{notice}</Notice>}
          {task.error && <Notice tone="danger">{task.error}</Notice>}
          <form
            className="portal-form"
            onSubmit={e => {
              e.preventDefault()
              task.run(async signal => {
                const res = await studentRequest('/student/auth/login', {
                  method: 'POST',
                  body: { id: identifier.trim(), password },
                  signal,
                })
                onSuccess(res)
              })
            }}
          >
            <Field
              label="Mã sinh viên hoặc Email"
              required
              autoComplete="username"
              value={identifier}
              onChange={e => setIdentifier(e.target.value)}
            />
            <Field
              label="Mật khẩu điểm danh"
              type="password"
              required
              autoComplete="current-password"
              value={password}
              onChange={e => setPassword(e.target.value)}
            />
            <Button type="submit" busy={task.busy}>
              Đăng nhập Sinh viên
            </Button>
          </form>
          <div className="portal-auth-links">
            <a href="#/checkin">Điểm danh nhanh bằng mã QR</a>
          </div>
        </div>
      </main>
    </div>
  )
}

function StudentPasswordCard({ token, onPasswordChanged }) {
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const task = useTask()

  return (
    <section className="student-card">
      <h2>Đổi mật khẩu</h2>
      {task.error && <Notice tone="danger">{task.error}</Notice>}
      <form
        className="portal-form"
        onSubmit={e => {
          e.preventDefault()
          task.run(async signal => {
            await studentRequest('/student/change-password', {
              method: 'POST',
              token,
              body: { current_password: currentPassword, new_password: newPassword },
              signal,
            })
            setCurrentPassword('')
            setNewPassword('')
            onPasswordChanged?.()
          })
        }}
      >
        <Field
          label="Mật khẩu hiện tại"
          type="password"
          required
          value={currentPassword}
          onChange={e => setCurrentPassword(e.target.value)}
        />
        <Field
          label="Mật khẩu mới (tối thiểu 6 ký tự)"
          type="password"
          required
          minLength={6}
          value={newPassword}
          onChange={e => setNewPassword(e.target.value)}
        />
        <Button type="submit" variant="secondary" busy={task.busy}>
          Lưu mật khẩu mới
        </Button>
      </form>
    </section>
  )
}
