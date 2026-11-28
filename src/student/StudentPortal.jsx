import { useEffect, useState } from 'react'
import { Badge, Button, Field, Notice } from '../ui/index.js'
import CameraCapture from '../camera/CameraCapture.jsx'
import logo from '../assets/android/ic_app_logo.png'
import { useTask } from '../shared/use-task.js'
import { readStudentSession, saveStudentSession, studentRequest } from './student-api.js'
import './student.css'

export default function StudentPortal() {
  const [session, setSession] = useState(() => readStudentSession())
  const [dashboard, setDashboard] = useState(null)
  const [history, setHistory] = useState([])
  const [tab, setTab] = useState('home') // 'home' | 'history' | 'face'
  const [capturing, setCapturing] = useState(false)
  const [feedback, setFeedback] = useState('')
  const task = useTask()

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
        onSuccess={loggedIn => {
          saveStudentSession(loggedIn)
          setSession(loggedIn)
        }}
      />
    )
  }

  const student = dashboard?.student || session.student
  const courses = dashboard?.courses || []

  async function enrollSelfFace(imageDataUrl) {
    task.run(async signal => {
      setFeedback('')
      const blob = await (await fetch(imageDataUrl)).blob()
      const form = new FormData()
      form.set('file', blob, blob.type === 'image/png' ? 'self.png' : 'self.jpg')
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
        <a className="student-brand" href="#/student">
          <img src={logo} alt="" />
          <span>IriAegis · Sinh viên</span>
        </a>
        <div className="student-top-actions">
          <span className="student-user-name">{student?.full_name}</span>
          <Button variant="quiet" onClick={logout}>
            Đăng xuất
          </Button>
        </div>
      </header>

      <nav className="student-tabs" aria-label="Điều hướng sinh viên">
        <button
          type="button"
          className={tab === 'home' ? 'is-active' : ''}
          onClick={() => setTab('home')}
        >
          Lớp học & Chuyên cần
        </button>
        <button
          type="button"
          className={tab === 'history' ? 'is-active' : ''}
          onClick={() => setTab('history')}
        >
          Lịch sử điểm danh
        </button>
        <button
          type="button"
          className={tab === 'face' ? 'is-active' : ''}
          onClick={() => setTab('face')}
        >
          Khuôn mặt & Tài khoản
        </button>
      </nav>

      <main className="student-main">
        {task.error && <Notice tone="danger">{task.error}</Notice>}
        {feedback && <Notice tone="success">{feedback}</Notice>}

        {tab === 'home' && (
          <>
            {student && !student.has_face_template && (
              <section className="student-card student-alert-card">
                <div>
                  <strong>Bạn chưa đăng ký khuôn mặt</strong>
                  <p className="ui-hint">
                    Đăng ký 1 lần để điểm danh Kiosk và QR nhanh trong 3 giây. Sau khi đăng ký, dữ
                    liệu sẽ được khóa an toàn.
                  </p>
                </div>
                <Button onClick={() => setTab('face')}>Đăng ký khuôn mặt ngay</Button>
              </section>
            )}

            <section className="student-card">
              <div className="student-row-between">
                <div>
                  <h1>Xin chào, {student?.full_name || student?.student_id}</h1>
                  <p className="ui-hint">MSSV: {student?.student_id}</p>
                </div>
                <a className="student-link-btn" href="#/checkin">
                  Nhập mã QR điểm danh
                </a>
              </div>
            </section>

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
                      <div className="student-progress-bar" aria-hidden="true">
                        <div style={{ width: `${pct}%` }} />
                      </div>
                      <p className="ui-hint">
                        Có mặt <strong>{course.present_count}</strong> / {course.total_sessions}{' '}
                        buổi
                        {course.late_count > 0 ? ` (${course.late_count} lần đi muộn)` : ''}
                        {warning ? ' · Cảnh báo chuyên cần thấp' : ''}
                      </p>
                      {course.active_session_id && (
                        <a
                          className="student-link-btn"
                          href={`#/checkin?s=${encodeURIComponent(course.active_session_id)}`}
                        >
                          Phiên đang mở · Điểm danh ngay →
                        </a>
                      )}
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
                    onCapture={image => enrollSelfFace(image)}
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
                  <Button busy={task.busy} onClick={() => setCapturing(true)}>
                    Mở camera đăng ký khuôn mặt
                  </Button>
                </>
              )}
            </section>

            <StudentPasswordCard token={session.access_token} />
          </>
        )}
      </main>
    </div>
  )
}

function StudentLogin({ onSuccess }) {
  const [identifier, setIdentifier] = useState('')
  const [password, setPassword] = useState('')
  const task = useTask()

  return (
    <div className="aegis-ui portal-auth">
      <main className="portal-auth-main">
        <div className="portal-auth-form">
          <a className="portal-auth-brand" href="#/student">
            <img src={logo} alt="" />
            IriAegis · Sinh viên
          </a>
          <h1>Cổng Sinh viên</h1>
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
            <a href="#/app/login">← Cổng Giảng viên / Admin</a>
            <a href="#/checkin">Điểm danh bằng mã QR</a>
          </div>
        </div>
      </main>
    </div>
  )
}

function StudentPasswordCard({ token }) {
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [saved, setSaved] = useState(false)
  const task = useTask()

  return (
    <section className="student-card">
      <h2>Đổi mật khẩu</h2>
      {task.error && <Notice tone="danger">{task.error}</Notice>}
      {saved && <Notice tone="success">Đã đổi mật khẩu thành công.</Notice>}
      <form
        className="portal-form"
        onSubmit={e => {
          e.preventDefault()
          setSaved(false)
          task.run(async signal => {
            await studentRequest('/student/change-password', {
              method: 'POST',
              token,
              body: { current_password: currentPassword, new_password: newPassword },
              signal,
            })
            setCurrentPassword('')
            setNewPassword('')
            setSaved(true)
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
