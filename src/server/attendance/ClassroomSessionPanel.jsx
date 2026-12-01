import { useEffect, useState } from 'react'
import { Badge, Button, Dialog, Field } from '../../ui/index.js'
import CameraCapture from '../../camera/CameraCapture.jsx'
import { appendLivenessChallenge } from '../../liveness/liveness-api.js'
import { useTask } from '../../shared/use-task.js'
import { useServer } from '../auth/ServerSessionProvider.jsx'
import { RequestError } from '../components/ServerResourceControls.jsx'

import { today } from '../api/dates.js'

const sessionFlagKey = course => `aegis.open-session:${course}:${today()}`

function hasStoredSessionFlag(course) {
  try {
    return !!course && localStorage.getItem(sessionFlagKey(course)) === '1'
  } catch {
    return false
  }
}

function setStoredSessionFlag(course, open) {
  try {
    if (!course) return
    if (open) localStorage.setItem(sessionFlagKey(course), '1')
    else localStorage.removeItem(sessionFlagKey(course))
  } catch {
    /* Storage unavailable. */
  }
}

export function ClassroomSessionPanel({ course, onCheckinRecorded }) {
  const { api } = useServer()
  const task = useTask()
  const [session, setSession] = useState(null)
  const [lateMinutes, setLateMinutes] = useState('15')
  const [mode, setMode] = useState(null) // 'kiosk' | 'qr' | null

  async function refresh(silent = false) {
    if (!course) return
    try {
      const data = await api.request(`/sessions/active?subject_id=${encodeURIComponent(course)}`)
      const activeSession = data?.active ? data.session : null
      setSession(activeSession)
      setStoredSessionFlag(course, !!activeSession)
    } catch (err) {
      if (!silent) task.setError(err.message)
    }
  }

  useEffect(() => {
    setSession(null)
    setMode(null)
    if (hasStoredSessionFlag(course)) refresh(true)
  }, [course])

  useEffect(() => {
    if (!session || session.status !== 'OPEN') return
    const timer = setInterval(() => {
      refresh(true)
    }, 3000)
    return () => clearInterval(timer)
  }, [session?.session_id, session?.status, course])

  if (!course) return null

  return (
    <section className="classroom-session-bar" aria-label="Phiên điểm danh buổi học">
      <RequestError error={task.error} />
      {!session ? (
        <div className="classroom-session-idle">
          <div className="classroom-session-intro">
            <strong>Phiên buổi học</strong>
            <p className="ui-hint">
              Mở phiên để tính đi muộn tự động, bật Kiosk 1:N hoặc chiếu mã QR xoay mỗi 20 giây.
            </p>
          </div>
          <div className="classroom-session-controls">
            <Field
              label="Đi muộn sau (phút)"
              type="number"
              min="1"
              max="240"
              value={lateMinutes}
              onChange={e => setLateMinutes(e.target.value)}
            />
            <Button
              busy={task.busy}
              onClick={() =>
                task.run(async signal => {
                  const created = await api.request('/sessions', {
                    method: 'POST',
                    body: {
                      subject_id: course,
                      late_after_minutes: Math.max(1, Number(lateMinutes) || 15),
                    },
                    signal,
                  })
                  setSession(created)
                  setStoredSessionFlag(course, true)
                })
              }
            >
              Mở phiên điểm danh
            </Button>
          </div>
        </div>
      ) : (
        <div className="classroom-session-live">
          <div className="classroom-session-meta">
            <div className="classroom-session-badges">
              <Badge tone={session.is_late_now ? 'warning' : 'success'}>
                {session.is_late_now ? 'Đang mở · Tính đi muộn' : 'Đang mở · Đúng giờ'}
              </Badge>
              <span className="classroom-session-stat">
                <strong>
                  {session.present_count}/{session.total_enrolled}
                </strong>{' '}
                có mặt
                {session.late_count > 0 ? ` · ${session.late_count} đi muộn` : ''}
              </span>
            </div>
            <p className="ui-hint">
              Mã QR xoay tự động mỗi 20 giây · Mã hiện tại:{' '}
              <strong className="qr-inline-code">{session.qr_code}</strong> ({session.qr_expires_in}
              s)
            </p>
          </div>
          <div className="ui-actions">
            <Button onClick={() => setMode('kiosk')}>Chế độ Kiosk (1:N)</Button>
            <Button variant="secondary" onClick={() => setMode('qr')}>
              Chiếu mã QR động
            </Button>
            <Button
              variant="quiet"
              busy={task.busy}
              onClick={() =>
                task.run(async signal => {
                  await api.request(`/sessions/${session.session_id}/close`, {
                    method: 'POST',
                    body: {},
                    signal,
                  })
                  setSession(null)
                  setStoredSessionFlag(course, false)
                  setMode(null)
                  onCheckinRecorded?.()
                })
              }
            >
              Đóng phiên
            </Button>
          </div>
        </div>
      )}

      {mode === 'kiosk' && session && (
        <KioskDialog
          course={course}
          session={session}
          onClose={() => setMode(null)}
          onRecorded={() => {
            refresh(true)
            onCheckinRecorded?.()
          }}
        />
      )}

      {mode === 'qr' && session && (
        <QrProjectorDialog
          session={session}
          onClose={() => {
            setMode(null)
            onCheckinRecorded?.()
          }}
        />
      )}
    </section>
  )
}

function KioskDialog({ course, session, onClose, onRecorded }) {
  const { api } = useServer()
  const task = useTask()
  const [lastResult, setLastResult] = useState(null)
  const [recentScans, setRecentScans] = useState([])
  const [cameraKey, setCameraKey] = useState(0)

  async function handleCapture(imageDataUrl, evidence) {
    task.run(async signal => {
      setLastResult(null)
      const blob = await (await fetch(imageDataUrl)).blob()
      const form = new FormData()
      form.set('subject_id', course)
      if (session?.session_id) form.set('class_session_id', session.session_id)
      form.set('file', blob, blob.type === 'image/png' ? 'kiosk.png' : 'kiosk.jpg')
      appendLivenessChallenge(form, evidence?.web_liveness?.challenge)
      const result = await api.request('/attendance/identify', {
        method: 'POST',
        body: form,
        signal,
      })
      setLastResult(result)
      setRecentScans(prev => {
        const entry = {
          id: `${result.student_id}-${Date.now()}`,
          studentId: result.student_id,
          fullName: result.full_name,
          time: result.checkin?.checkin_time || '—',
          already: Boolean(result.already_checked_in),
          late: result.attendance_status === 'LATE',
          confidence: Math.round((result.face_confidence ?? result.face_similarity ?? 0) * 100),
        }
        return [entry, ...prev.filter(item => item.studentId !== result.student_id)].slice(0, 5)
      })
      onRecorded?.()
      setTimeout(() => {
        setCameraKey(k => k + 1)
      }, 2200)
    })
  }

  return (
    <Dialog
      open
      className="dialog-wide"
      title="Kiosk điểm danh tự động (1:N)"
      description={session.subject_name ? `${course} · ${session.subject_name}` : course}
      onClose={() => {
        if (!task.busy) onClose()
      }}
      footer={
        <Button variant="secondary" disabled={task.busy} onClick={onClose}>
          Đóng Kiosk
        </Button>
      }
    >
      <div className="kiosk-body">
        <div className="kiosk-camera-col">
          <div className="kiosk-camera-wrap">
            <CameraCapture
              key={cameraKey}
              embedded
              livenessRequired
              onCapture={(image, evidence) => handleCapture(image, evidence)}
            />
          </div>
        </div>
        <div className="kiosk-status-col">
          <div className="kiosk-session-strip">
            <Badge tone={session.is_late_now ? 'warning' : 'success'}>
              {session.is_late_now ? 'Đang mở · Tính đi muộn' : 'Đang mở · Đúng giờ'}
            </Badge>
            <span>
              <strong>
                {session.present_count}/{session.total_enrolled}
              </strong>{' '}
              sinh viên có mặt
            </span>
          </div>

          <RequestError error={task.error} />

          {lastResult ? (
            <div
              role="status"
              className={
                'kiosk-result-card ' + (lastResult.already_checked_in ? 'is-repeat' : 'is-success')
              }
            >
              <div className="kiosk-result-head">
                <Badge tone={lastResult.already_checked_in ? 'warning' : 'success'}>
                  {lastResult.already_checked_in
                    ? 'Đã điểm danh trước đó'
                    : lastResult.attendance_status === 'LATE'
                      ? 'Điểm danh · Đi muộn'
                      : 'Điểm danh · Đúng giờ'}
                </Badge>
                <span className="kiosk-result-time">{lastResult.checkin?.checkin_time || '—'}</span>
              </div>
              <h3>{lastResult.full_name}</h3>
              <p className="kiosk-result-meta">
                MSSV <strong>{lastResult.student_id}</strong> · Độ tin cậy{' '}
                <strong>
                  {Math.round(
                    (lastResult.face_confidence ?? lastResult.face_similarity ?? 0) * 100
                  )}
                  %
                </strong>
              </p>
            </div>
          ) : (
            <div className="kiosk-guide-card">
              <h3>Sẵn sàng nhận diện</h3>
              <ol>
                <li>Đứng trực diện trước camera trong vòng 1–2 giây.</li>
                <li>Thực hiện chớp mắt và quay đầu nhẹ theo hướng dẫn.</li>
                <li>Hệ thống tự tìm đúng sinh viên trong lớp không cần nhập MSSV.</li>
              </ol>
            </div>
          )}

          {recentScans.length > 0 && (
            <div className="kiosk-recent">
              <h4>Vừa quét trong phiên này</h4>
              <ul>
                {recentScans.map(scan => (
                  <li key={scan.id}>
                    <span>
                      <strong>{scan.fullName}</strong> ({scan.studentId})
                    </span>
                    <span className="kiosk-recent-meta">
                      {scan.confidence}% · {scan.time}
                    </span>
                  </li>
                ))}
              </ul>
            </div>
          )}
        </div>
      </div>
    </Dialog>
  )
}

function QrProjectorDialog({ session, onClose }) {
  const [qrDataUrl, setQrDataUrl] = useState('')
  const [copied, setCopied] = useState(false)
  const checkinUrl = `${window.location.origin}/#/checkin?s=${encodeURIComponent(
    session.session_id
  )}&t=${encodeURIComponent(session.qr_code || '')}`

  useEffect(() => {
    let active = true
    import('qrcode')
      .then(mod => (mod.default || mod).toDataURL(checkinUrl, { width: 320, margin: 2 }))
      .then(url => {
        if (active) setQrDataUrl(url)
      })
      .catch(() => {})
    return () => {
      active = false
    }
  }, [checkinUrl])

  return (
    <Dialog
      open
      className="dialog-wide"
      title={`Mã QR điểm danh · ${session.subject_name || session.subject_id}`}
      onClose={onClose}
      footer={
        <>
          <Button
            variant="secondary"
            onClick={() => {
              navigator.clipboard?.writeText(checkinUrl).catch(() => {})
              setCopied(true)
              setTimeout(() => setCopied(false), 2000)
            }}
          >
            {copied ? 'Đã sao chép liên kết' : 'Sao chép link check-in'}
          </Button>
          <Button onClick={onClose}>Đóng màn chiếu</Button>
        </>
      }
    >
      <div className="qr-projector">
        <div className="qr-projector-code">
          {qrDataUrl && (
            <img
              src={qrDataUrl}
              alt="Mã QR điểm danh tự xoay mỗi 20 giây"
              width={260}
              height={260}
            />
          )}
          <div className="qr-pin-box">
            <span>Mã xác nhận xoay mỗi 20 giây</span>
            <strong>{session.qr_code || '------'}</strong>
            <small>Đổi mã sau {session.qr_expires_in}s</small>
          </div>
        </div>
        <div className="qr-projector-live">
          <div className="qr-projector-summary">
            <Badge tone={session.is_late_now ? 'warning' : 'success'}>
              {session.is_late_now ? 'Đang tính đi muộn' : 'Đang tính đúng giờ'}
            </Badge>
            <p className="qr-counter">
              <strong>{session.present_count}</strong> / {session.total_enrolled} sinh viên đã có
              mặt
            </p>
            <p className="ui-hint">
              Sinh viên quét QR bằng điện thoại hoặc vào{' '}
              <a href={checkinUrl} target="_blank" rel="noreferrer">
                trang điểm danh
              </a>
              .
            </p>
          </div>
          {session.recent?.length > 0 && (
            <div className="qr-recent">
              <h4>Vừa điểm danh</h4>
              <ul>
                {session.recent.slice(0, 6).map(item => (
                  <li key={item.checkin_id}>
                    <span>
                      <strong>{item.student_name}</strong> ({item.student_id})
                    </span>
                    <small>
                      {item.checkin_time} ·{' '}
                      {item.attendance_status === 'LATE' ? 'Đi muộn' : 'Đúng giờ'}
                    </small>
                  </li>
                ))}
              </ul>
            </div>
          )}
        </div>
      </div>
    </Dialog>
  )
}
