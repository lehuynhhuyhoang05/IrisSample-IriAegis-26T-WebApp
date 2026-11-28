import { Camera, CameraOff, Check, RefreshCcw, X } from '../ui/icons.js'
import androidLogo from '../assets/android/ic_app_logo.png'
import androidWarning from '../assets/android/ic_warning.svg'
import { usePhotoCamera } from './use-photo-camera.js'

export default function PhotoCamera({ embedded = false, onCapture, livenessRequired = false }) {
  const needsLiveness = livenessRequired || !embedded
  const Container = embedded ? 'div' : 'main'
  const {
    videoRef,
    camera,
    face,
    count,
    faceBoxes,
    showFaces,
    setShowFaces,
    photo,
    error,
    setError,
    interrupted,
    liveness,
    start,
    stop,
    capture,
    retryUpload,
  } = usePhotoCamera(needsLiveness)

  const faceText = {
    idle: 'Đang chờ camera',
    loading: 'Đang tải bộ phát hiện...',
    searching: 'Chưa thấy khuôn mặt',
    found: count > 1 ? `Phát hiện ${count} khuôn mặt` : 'Đã phát hiện khuôn mặt',
    error: 'Không tải được bộ phát hiện',
  }[face]

  return (
    <div className={'app-shell' + (embedded ? ' embedded-camera' : '')}>
      {!embedded && (
        <header className="topbar">
          <div className="brand">
            <span className="brand-icon">
              <img src={androidLogo} alt="" />
            </span>
            <span>
              Iri<span>Aegis</span>
              <small>ATTENDANCE SYSTEM</small>
            </span>
          </div>
          <div className="top-right">
            <a href="#/app">Mở quản lý</a>
            <span className="prototype">
              <span /> Bản thử nghiệm
            </span>
            <span className="avatar">IA</span>
          </div>
        </header>
      )}
      <Container className="main">
        {!embedded && (
          <div className="heading">
            <h1>Chụp ảnh khuôn mặt</h1>
            <p>Đặt khuôn mặt vào giữa khung hình</p>
          </div>
        )}
        <div className="workspace">
          <section className="camera-card" aria-label="Chụp ảnh khuôn mặt">
            {needsLiveness && (
              <p className="liveness-disclosure">Ảnh chụp sẽ gửi đến dịch vụ liveness.</p>
            )}
            <div className={'viewport ' + (photo ? 'has-photo' : '')}>
              <video
                ref={videoRef}
                autoPlay
                muted
                playsInline
                disablePictureInPicture
                className={camera === 'active' && !photo ? 'visible' : ''}
              />
              {photo && <img src={photo} alt="Ảnh khuôn mặt vừa chụp" />}
              {!photo && camera !== 'active' && (
                <div className="camera-placeholder">
                  <div className="camera-symbol">
                    <Camera size={32} strokeWidth={1.6} />
                  </div>
                  <strong>
                    {camera === 'loading' ? 'Đang kết nối camera...' : 'Sẵn sàng khi bạn sẵn sàng'}
                  </strong>
                  <span>Bật camera để bắt đầu chụp ảnh</span>
                </div>
              )}
              {camera === 'active' && !photo && (
                <div
                  className={'face-guide' + (face === 'found' && count === 1 ? ' detected' : '')}
                  aria-hidden="true"
                />
              )}
              {camera === 'active' && !photo && showFaces && (
                <div className="face-detection-overlay" aria-hidden="true">
                  {faceBoxes.map((row, index) => (
                    <div
                      className="face-detection-box"
                      key={index}
                      style={{
                        left: `${row.preview.left}%`,
                        top: `${row.preview.top}%`,
                        width: `${row.preview.width}%`,
                        height: `${row.preview.height}%`,
                      }}
                    >
                      <span>
                        {index + 1}
                        {Number.isFinite(row.score) ? ` · ${Math.round(row.score * 100)}%` : ''}
                      </span>
                    </div>
                  ))}
                </div>
              )}
              {photo && (
                <div className="photo-label">
                  <Check size={14} /> ẢNH ĐÃ CHỤP
                </div>
              )}
            </div>
            <div className="card-bottom">
              <div className="detect-status" role="status" aria-live="polite">
                <span
                  className={
                    'status-dot ' +
                    ((photo ? liveness?.state === 'real' : face === 'found' && count === 1)
                      ? 'success'
                      : '')
                  }
                  aria-hidden="true"
                />
                <strong>
                  {photo
                    ? {
                        checking: 'Đang gửi ảnh kiểm tra liveness…',
                        real: 'Dịch vụ trả kết quả REAL',
                        fake: 'Dịch vụ trả kết quả FAKE',
                        error: 'Chưa kiểm tra được liveness',
                      }[liveness?.state] || 'Ảnh xem trước'
                    : faceText}
                </strong>
              </div>
              <div className="actions">
                {camera === 'active' ? (
                  <>
                    <button type="button" className="btn secondary" onClick={stop}>
                      <CameraOff size={18} /> Tắt camera
                    </button>
                    <button type="button" className="btn primary" onClick={capture}>
                      <Camera size={18} /> Chụp ảnh
                    </button>
                  </>
                ) : (
                  <button
                    type="button"
                    className="btn primary"
                    onClick={start}
                    disabled={camera === 'loading'}
                  >
                    {photo ? <RefreshCcw size={18} /> : <Camera size={18} />}{' '}
                    {photo ? 'Chụp lại' : camera === 'loading' ? 'Đang mở...' : 'Bật camera'}
                  </button>
                )}
              </div>
            </div>
            {photo && onCapture && (
              <button
                type="button"
                className="btn primary"
                disabled={needsLiveness && liveness?.state !== 'real'}
                onClick={() => onCapture(photo, liveness?.result || null)}
              >
                Sử dụng ảnh này
              </button>
            )}
            {camera === 'active' && !photo && (
              <label className="face-detection-option">
                <input
                  type="checkbox"
                  checked={showFaces}
                  onChange={event => setShowFaces(event.target.checked)}
                />
                Hiện vị trí khuôn mặt
              </label>
            )}
            {liveness?.state === 'fake' && (
              <p className="error" role="alert">
                Dịch vụ nhóm 4 đánh giá ảnh không đạt liveness. Hãy chụp lại.
              </p>
            )}
            {liveness?.state === 'error' && (
              <div className="error" role="alert">
                {liveness.error}
                {retryUpload && (
                  <button type="button" onClick={retryUpload}>
                    Thử gửi lại
                  </button>
                )}
              </div>
            )}
            {liveness?.result && (
              <details className="liveness-details">
                <summary>Chi tiết kết quả liveness</summary>
                <p>
                  REAL: {liveness.result.real_score} · SPOOF: {liveness.result.spoof_score} · Ngưỡng
                  server: {liveness.result.threshold_used}
                </p>
                <p>Kết quả chống giả trên ảnh, chưa xác minh danh tính hoặc ghi nhận điểm danh.</p>
              </details>
            )}
            {interrupted && camera === 'active' && (
              <div className="error" role="alert">
                <img className="android-notice-icon" src={androidWarning} alt="" />
                Video tạm dừng.{' '}
                <button type="button" onClick={start}>
                  Mở lại camera
                </button>
              </div>
            )}
            {error && (
              <div className="error" role="alert">
                <img className="android-notice-icon" src={androidWarning} alt="" />
                {error}
                <button type="button" onClick={() => setError('')} aria-label="Đóng">
                  <X size={16} />
                </button>
              </div>
            )}
          </section>
        </div>
      </Container>
    </div>
  )
}
