import { useEffect, useState } from 'react'
import { Badge, Button, Field, Notice } from '../ui/index.js'
import CameraCapture from '../camera/CameraCapture.jsx'
import { appendLivenessChallenge } from '../liveness/liveness-api.js'
import logo from '../assets/android/ic_app_logo.png'
import { useTask } from '../shared/use-task.js'
import { readStudentSession, studentRequest } from './student-api.js'
import './student.css'

export default function PublicCheckinPage({ path }) {
  const query = path.includes('?') ? path.split('?')[1] : ''
  const params = new URLSearchParams(query)
  const initialSession = params.get('s') || ''
  const initialCode = params.get('t') || ''

  const savedStudent = readStudentSession()
  const [sessionId, setSessionId] = useState(initialSession)
  const [qrCode, setQrCode] = useState(initialCode)
  const [studentId, setStudentId] = useState(savedStudent?.student?.student_id || '')
  const [useSavedAccount, setUseSavedAccount] = useState(!!savedStudent?.access_token)
  const [sessionInfo, setSessionInfo] = useState(null)
  const [loadError, setLoadError] = useState('')
  const [openCourses, setOpenCourses] = useState([])
  const [studentFaceReady, setStudentFaceReady] = useState(savedStudent?.student?.has_face_template)
  const [step, setStep] = useState('form') // 'form' | 'camera' | 'done'
  const [receipt, setReceipt] = useState(null)
  const task = useTask()

  useEffect(() => {
    document.title = 'IriAegis — Điểm danh QR'
  }, [])

  // Auto-discover active sessions & face status for logged-in students so they never have to copy a UUID.
  useEffect(() => {
    if (!savedStudent?.access_token) return
    let active = true
    studentRequest('/student/me', { token: savedStudent.access_token })
      .then(me => {
        if (!active) return
        setStudentFaceReady(me?.student?.has_face_template)
        const opened = (me?.courses || []).filter(c => c.active_session_id)
        setOpenCourses(opened)
        if (!initialSession && opened.length === 1 && !opened[0].checked_in_active_session) {
          setSessionId(opened[0].active_session_id)
        }
      })
      .catch(() => {})
    return () => {
      active = false
    }
  }, [savedStudent?.access_token, initialSession])

  function handleSessionInput(raw) {
    const value = raw.trim()
    const matchSession = value.match(/[?&]s=([^&#]+)/)
    const matchCode = value.match(/[?&]t=(\d{6})/)
    if (matchSession) {
      setSessionId(decodeURIComponent(matchSession[1]))
      if (matchCode) setQrCode(matchCode[1])
    } else {
      setSessionId(raw)
    }
  }

  useEffect(() => {
    if (!sessionId) return
    let active = true
    setLoadError('')
    studentRequest(`/checkin/session/${encodeURIComponent(sessionId)}`)
      .then(data => {
        if (active) setSessionInfo(data)
      })
      .catch(err => {
        if (active) {
          setSessionInfo(null)
          setLoadError(err.message)
        }
      })
    return () => {
      active = false
    }
  }, [sessionId])

  async function submitFrame(imageDataUrl, evidence) {
    task.run(async signal => {
      const blob = await (await fetch(imageDataUrl)).blob()
      const form = new FormData()
      form.set('session_id', sessionId.trim())
      form.set('qr_code', qrCode.trim())
      if (!useSavedAccount && studentId.trim()) form.set('student_id', studentId.trim())
      form.set('file', blob, blob.type === 'image/png' ? 'qr.png' : 'qr.jpg')
      appendLivenessChallenge(form, evidence?.web_liveness?.challenge)

      const result = await studentRequest('/checkin/qr', {
        method: 'POST',
        body: form,
        token: useSavedAccount ? savedStudent?.access_token : undefined,
        signal,
      })
      setReceipt(result)
      setStep('done')
    })
  }

  return (
    <div className="aegis-ui student-shell">
      <header className="student-topbar">
        <div className="student-topbar-inner">
          <a className="student-brand" href="#/student">
            <img src={logo} alt="" />
            <span>IriAegis · Điểm danh QR</span>
          </a>
          <a className="student-top-link" href="#/student">
            Cổng Sinh viên →
          </a>
        </div>
      </header>

      <main className="student-main is-narrow">
        <div className="checkin-steps" aria-label="Tiến trình điểm danh">
          <span className={step === 'form' ? 'is-current' : ''}>1. Xác nhận mã</span>
          <span>→</span>
          <span className={step === 'camera' ? 'is-current' : ''}>2. Quét khuôn mặt</span>
          <span>→</span>
          <span className={step === 'done' ? 'is-current' : ''}>3. Hoàn tất</span>
        </div>

        {loadError && <Notice tone="danger">{loadError}</Notice>}
        {task.error && <Notice tone="danger">{task.error}</Notice>}

        {sessionInfo && (
          <section className="student-card">
            <div className="student-row-between">
              <div>
                <h1>{sessionInfo.subject_name}</h1>
                <p className="ui-hint">
                  {sessionInfo.subject_id} · {sessionInfo.session_date}
                </p>
              </div>
              <Badge
                tone={
                  sessionInfo.status !== 'OPEN'
                    ? 'danger'
                    : sessionInfo.is_late_now
                      ? 'warning'
                      : 'success'
                }
              >
                {sessionInfo.status !== 'OPEN'
                  ? 'Phiên đã đóng'
                  : sessionInfo.is_late_now
                    ? 'Đang tính muộn'
                    : 'Đang mở · Đúng giờ'}
              </Badge>
            </div>
          </section>
        )}

        {step === 'done' && receipt ? (
          <section className="student-card student-success-card" role="status">
            <Badge tone={receipt.attendance_status === 'LATE' ? 'warning' : 'success'}>
              {receipt.already_checked_in
                ? 'Bạn đã điểm danh buổi này rồi'
                : receipt.attendance_status === 'LATE'
                  ? 'Điểm danh thành công · Đi muộn'
                  : 'Điểm danh thành công · Đúng giờ'}
            </Badge>
            <h2>{receipt.full_name}</h2>
            <p>
              MSSV: <strong>{receipt.student_id}</strong> · Lúc{' '}
              <strong>{receipt.checkin?.checkin_time || '—'}</strong> · Khớp khuôn mặt{' '}
              <strong>
                {Math.round((receipt.face_confidence ?? receipt.face_similarity ?? 0) * 100)}%
              </strong>
            </p>
            <div className="ui-actions">
              <a className="student-link-btn" href="#/student">
                Xem chuyên cần của tôi
              </a>
            </div>
          </section>
        ) : step === 'camera' ? (
          <section className="student-card">
            <h2>Xác thực khuôn mặt trực tiếp</h2>
            <p className="ui-hint">
              Giữ thẳng mặt trong khung hình để xác minh người thật và đối chiếu hồ sơ.
            </p>
            <CameraCapture
              embedded
              livenessRequired
              onCapture={(image, evidence) => submitFrame(image, evidence)}
            />
            <div className="ui-actions">
              <Button variant="quiet" disabled={task.busy} onClick={() => setStep('form')}>
                ← Quay lại
              </Button>
            </div>
          </section>
        ) : (
          <section className="student-card">
            <h2>Điểm danh bằng khuôn mặt</h2>
            {useSavedAccount && savedStudent?.student ? (
              <div className="student-logged-chip">
                <div>
                  <strong>{savedStudent.student.full_name}</strong>
                  <small>{savedStudent.student.student_id} (đã đăng nhập)</small>
                </div>
                <Button variant="quiet" onClick={() => setUseSavedAccount(false)}>
                  Đổi MSSV
                </Button>
              </div>
            ) : (
              <Field
                label="Mã sinh viên (MSSV)"
                required
                value={studentId}
                onChange={e => setStudentId(e.target.value)}
                placeholder="Ví dụ: 0892050016"
              />
            )}

            {useSavedAccount && studentFaceReady === false && (
              <Notice tone="warning">
                Bạn chưa đăng ký khuôn mặt trên hệ thống. Hãy{' '}
                <a href="#/student" style={{ fontWeight: 600, textDecoration: 'underline' }}>
                  vào Cổng Sinh viên đăng ký khuôn mặt
                </a>{' '}
                trước khi quét điểm danh QR.
              </Notice>
            )}

            {!initialSession && openCourses.length > 0 && (
              <div className="student-open-sessions">
                <p className="ui-hint" style={{ marginBottom: 8 }}>
                  Phiên đang mở của lớp bạn:
                </p>
                <div className="ui-actions" style={{ flexWrap: 'wrap' }}>
                  {openCourses.map(c => (
                    <Button
                      key={c.subject_id}
                      variant={sessionId === c.active_session_id ? 'primary' : 'secondary'}
                      onClick={() => setSessionId(c.active_session_id)}
                    >
                      {c.subject_id} · {c.subject_name}
                      {c.checked_in_active_session ? ' (Đã điểm danh)' : ''}
                    </Button>
                  ))}
                </div>
              </div>
            )}

            {!initialSession && (
              <Field
                label="Mã phiên điểm danh (hoặc dán link QR)"
                required
                value={sessionId}
                onChange={e => handleSessionInput(e.target.value)}
                placeholder="Quét mã QR trên màn chiếu hoặc dán link/mã phiên"
                hint="Dán nguyên link check-in để tự điền mã phiên và mã 6 số."
              />
            )}

            <div className="qr-code-input">
              <Field
                label="Mã xác nhận 6 số trên màn chiếu"
                required
                inputMode="numeric"
                maxLength={6}
                placeholder="000000"
                value={qrCode}
                onChange={e => setQrCode(e.target.value)}
                hint="Mã tự xoay mỗi 20 giây trên màn hình giảng viên."
              />
            </div>

            <Button
              disabled={
                !sessionId.trim() ||
                qrCode.trim().length !== 6 ||
                (!useSavedAccount && !studentId.trim()) ||
                sessionInfo?.status === 'CLOSED'
              }
              busy={task.busy}
              onClick={() => {
                task.setError('')
                setStep('camera')
              }}
            >
              Mở camera &amp; Điểm danh khuôn mặt
            </Button>
          </section>
        )}
      </main>
    </div>
  )
}
