import { Camera, RefreshCcw } from '../ui/icons.js'
import FaceGuide from './FaceGuide.jsx'
import logo from '../assets/android/ic_app_logo.png'
import './full-liveness.css'
import { FLASH_LIMITS } from './flash-challenge.js'
import { downloadFlashSupport } from './support-report.js'
import { useLivenessCamera } from './use-liveness-camera.js'

export default function FullLivenessCamera({ embedded = false, onCapture }) {
  const Container = embedded ? 'div' : 'main'
  const {
    videoRef,
    diagnostics,
    status,
    photo,
    result,
    error,
    flashColor,
    metrics,
    cameraLock,
    showDetails,
    setShowDetails,
    consent,
    setConsent,
    faces,
    insideGuide,
    flashReport,
    downloadMeasurement,
    start,
    cancel,
    fail,
  } = useLivenessCamera()
  const running = !['idle', 'failed', 'real', 'fake'].includes(status.state)
  const hasCamera = ['opening', 'waiting', 'blink', 'turn', 'flash'].includes(status.state)
  const message =
    {
      opening: 'Đang mở camera…',
      checking: 'Đang kiểm tra ảnh…',
      real: 'Đã hoàn tất kiểm tra',
      fake: 'Chưa xác thực được ảnh',
    }[status.state] ||
    (status.message === 'Sẵn sàng xác thực' ? 'Đặt khuôn mặt vào giữa khung' : status.message)
  const errorMessage = diagnostics
    ? error
    : /Phản xạ đỏ|kiểm tra phản xạ/.test(error)
      ? 'Chưa đo được phản xạ ánh sáng. Đưa mặt gần màn hình, tránh ngược sáng và thử lại.'
      : /Chuyển động nhảy khung/.test(error)
        ? 'Hình ảnh chưa ổn định. Giữ máy cố định và thử lại.'
        : /Lỗi phân tích camera/.test(error)
          ? 'Không đọc được hình ảnh. Hãy mở lại camera và thử lại.'
          : /liveness|MiniVision|API|proxy|cổng 8000/i.test(error)
            ? 'Chưa thể hoàn tất kiểm tra ảnh. Kiểm tra kết nối mạng và thử lại.'
            : error
  return (
    <div className={'app-shell full-liveness' + (embedded ? ' embedded-camera' : '')}>
      {!embedded && (
        <header className="topbar">
          <div className="brand">
            <span className="brand-icon">
              <img src={logo} alt="" />
            </span>
            <span>IriAegis</span>
          </div>
          <a href="#/app">Mở quản lý</a>
        </header>
      )}
      <Container className="main">
        {!embedded && (
          <div className="heading">
            <h1>Xác thực khuôn mặt</h1>
          </div>
        )}
        <section className="camera-card" aria-label="Kiểm tra liveness">
          <div className={'viewport' + (photo ? ' has-photo' : '')}>
            <video
              ref={videoRef}
              autoPlay
              muted
              playsInline
              disablePictureInPicture
              className={hasCamera ? 'visible' : ''}
            />
            {photo && <img src={photo} alt="Ảnh sau kiểm tra liveness" />}
            {!hasCamera && !photo && (
              <div className="camera-placeholder">
                <Camera size={32} aria-hidden="true" />
              </div>
            )}
            {!photo && (
              <FaceGuide
                color={flashColor}
                valid={insideGuide}
                failed={status.state === 'failed'}
              />
            )}
            {diagnostics && showDetails && hasCamera && (
              <div className="face-detection-overlay" aria-hidden="true">
                {faces.map((face, index) => (
                  <div
                    className="face-detection-box"
                    key={index}
                    style={{
                      left: `${face.preview.left}%`,
                      top: `${face.preview.top}%`,
                      width: `${face.preview.width}%`,
                      height: `${face.preview.height}%`,
                    }}
                  >
                    <span>{index + 1}</span>
                  </div>
                ))}
              </div>
            )}
          </div>
          <div className="card-bottom">
            <div className="detect-status" role="status" aria-live="polite">
              <strong>{message}</strong>
            </div>
            {!running && !photo && (
              <>
                <p className="liveness-brightness-hint">
                  Tăng độ sáng màn hình trước khi xác thực.
                </p>
                <label className="full-liveness-consent">
                  <input
                    type="checkbox"
                    checked={consent}
                    onChange={e => setConsent(e.target.checked)}
                  />
                  Tôi đồng ý dùng ánh sáng đỏ/xanh và gửi ảnh để xác thực.
                </label>
              </>
            )}
            <div className="actions">
              {running ? (
                <button type="button" className="btn secondary" onClick={cancel}>
                  Hủy xác thực
                </button>
              ) : (
                <button
                  type="button"
                  className={
                    'btn ' + (status.state === 'real' && onCapture ? 'secondary' : 'primary')
                  }
                  disabled={!consent}
                  onClick={start}
                >
                  {status.state === 'idle' ? <Camera size={18} /> : <RefreshCcw size={18} />}{' '}
                  {status.state === 'idle' ? 'Bắt đầu xác thực' : 'Xác thực lại'}
                </button>
              )}
            </div>
          </div>
          {error && (
            <p className="error" role="alert">
              {errorMessage}
            </p>
          )}
          {status.state === 'failed' && flashReport && (
            <button type="button" className="camera-support-link" onClick={downloadFlashSupport}>
              Lưu thông tin lỗi
            </button>
          )}
          {status.state === 'fake' && (
            <p className="error" role="alert">
              Ảnh chưa đạt kiểm tra người thật. Hãy dùng khuôn mặt trực tiếp và thử lại.
            </p>
          )}
          {photo && onCapture && (
            <button
              type="button"
              className="btn primary"
              disabled={status.state !== 'real'}
              onClick={() => {
                if (status.state === 'real' && result?.is_real) onCapture(photo, result)
              }}
            >
              Sử dụng ảnh này
            </button>
          )}
          {diagnostics && (
            <details
              className="liveness-details"
              open={showDetails}
              onToggle={event => setShowDetails(event.currentTarget.open)}
            >
              <summary>Thông tin kiểm tra</summary>
              <p>
                Luồng liveness trên Web; chưa đối sánh danh tính hoặc ràng buộc xác thực vào API
                điểm danh.
              </p>
              {cameraLock && (!cameraLock.exposure || !cameraLock.whiteBalance) && (
                <p>
                  Camera không xác nhận khóa đủ phơi sáng/cân bằng trắng. Vẫn đo phản xạ; chưa xác
                  nhận tương đương phần cứng Android.
                </p>
              )}
              {metrics && (
                <>
                  <p>
                    EyeBlink: {metrics.blinkLeft?.toFixed(2) ?? '—'} /{' '}
                    {metrics.blinkRight?.toFixed(2) ?? '—'} · Mắt mở:{' '}
                    {metrics.calibrating
                      ? 'đang hiệu chuẩn'
                      : `${metrics.eyeLeft?.toFixed(2) ?? '—'} / ${metrics.eyeRight?.toFixed(2) ?? '—'}`}{' '}
                    · {metrics.count} mặt
                  </p>
                  <p>
                    Góc quay/ngẩng/nghiêng: {metrics.yaw?.toFixed(1) ?? '—'}° /{' '}
                    {metrics.pitch?.toFixed(1) ?? '—'}° / {metrics.roll?.toFixed(1) ?? '—'}°
                  </p>
                  {metrics.motion && (
                    <p>
                      Chênh lệch frame: {metrics.motion.yaw.toFixed(1)}° /{' '}
                      {metrics.motion.pitch.toFixed(1)}° / {metrics.motion.roll.toFixed(1)}° ·{' '}
                      {Math.round(metrics.motion.intervalMs)} ms
                    </p>
                  )}
                </>
              )}
              {metrics && (
                <p>
                  Xử lý: {metrics.delegate}
                  {metrics.restartReason ? ` · Bắt đầu lại: ${metrics.restartReason}` : ''}
                </p>
              )}
              {metrics?.frameSource && (
                <p>
                  Nguồn frame: {metrics.frameSource} · Suy luận: {Math.round(metrics.processingMs)}{' '}
                  ms
                </p>
              )}
              {metrics?.cameraState && <p>Camera: {metrics.cameraState}</p>}
              {flashReport && (
                <p>
                  Flash: shift {flashReport.shift?.toFixed(3) ?? '—'} /{' '}
                  {FLASH_LIMITS.shift.toFixed(3)} · normR {flashReport.normRed?.toFixed(3) ?? '—'} /{' '}
                  {FLASH_LIMITS.normRed.toFixed(3)} · normB{' '}
                  {flashReport.normBlue?.toFixed(3) ?? '—'} / {FLASH_LIMITS.normBlue.toFixed(3)} ·
                  Mẫu nền/đỏ/xanh: {flashReport.counts.baseline}/{flashReport.counts.red}/
                  {flashReport.counts.blue}
                </p>
              )}
              {flashReport && (
                <button type="button" className="btn secondary" onClick={downloadMeasurement}>
                  Tải số đo ánh sáng (.json)
                </button>
              )}
              {result && (
                <p>
                  MiniVision: {result.result} · REAL {result.real_score} · Ngưỡng{' '}
                  {result.threshold_used} · Flash shift {result.web_liveness.flash.shift.toFixed(3)}
                </p>
              )}
            </details>
          )}
          {diagnostics && !embedded && (
            <a className="passive-test-link" href="#/camera/passive">
              Thử riêng API phân loại ảnh
            </a>
          )}
        </section>
      </Container>
      {['red', 'blue'].includes(flashColor) && (
        <button
          type="button"
          className="liveness-flash-stop"
          onClick={() => fail('Đã dừng kiểm tra ánh sáng. Bạn có thể thử lại.')}
        >
          Dừng kiểm tra ánh sáng
        </button>
      )}
    </div>
  )
}
