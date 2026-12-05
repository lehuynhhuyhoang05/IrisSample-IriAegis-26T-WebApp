import { useEffect, useState } from 'react'
import { Button, Dialog, Field } from '../../ui/index.js'
import CameraCapture from '../../camera/CameraCapture.jsx'
import { useTask } from '../../shared/use-task.js'
import { formatOptimizationNote, prepareFacePhoto } from '../../shared/prepare-photo.js'
import { useServer } from '../auth/ServerSessionProvider.jsx'
import { RequestError } from '../components/ServerResourceControls.jsx'

export function StudentPhotoDialog({ id, onClose }) {
  const { api } = useServer(),
    task = useTask()
  const [source, setSource] = useState(''),
    [capturing, setCapturing] = useState(false),
    [file, setFile] = useState(null),
    [fileName, setFileName] = useState('face.jpg'),
    [note, setNote] = useState(''),
    [preparing, setPreparing] = useState(false),
    [saved, setSaved] = useState(null)
  useEffect(() => {
    if (source.startsWith('blob:')) return () => URL.revokeObjectURL(source)
  }, [source])
  const path = `/students/${encodeURIComponent(id)}/photo`
  return (
    <Dialog
      open
      title="Ảnh khuôn mặt sinh viên"
      onClose={() => {
        if (!task.busy && !preparing) onClose()
      }}
      footer={
        <>
          <Button variant="secondary" onClick={onClose} disabled={task.busy || preparing}>
            Đóng
          </Button>
          <Button
            disabled={!file || capturing || preparing}
            busy={task.busy}
            onClick={() =>
              task.run(async signal => {
                const body = new FormData()
                body.set('file', file, fileName)
                const result = await api.request(path, { method: 'POST', body, signal })
                setSaved(result || {})
                setFile(null)
                setNote('')
              })
            }
          >
            Lưu ảnh lên server
          </Button>
        </>
      }
    >
      <RequestError error={task.error} />
      {saved && (
        <>
          <p role="status">Đã lưu ảnh lên server.</p>
          {saved.face_enrolled === true && (
            <p className="ui-hint">Dữ liệu nhận diện khuôn mặt đã sẵn sàng cho điểm danh AI.</p>
          )}
          {saved.face_enrolled === false && saved.face_warning && (
            <p className="ui-hint">
              Ảnh hồ sơ đã lưu nhưng chưa trích xuất được dữ liệu khuôn mặt: {saved.face_warning}
            </p>
          )}
        </>
      )}
      {capturing ? (
        <>
          <CameraCapture
            embedded
            livenessRequired
            onCapture={async image => {
              const blob = await (await fetch(image)).blob()
              setFile(blob)
              setFileName(blob.type === 'image/png' ? 'face.png' : 'face.jpg')
              setSource(image)
              setNote('')
              setCapturing(false)
              setSaved(null)
            }}
          />
          <Button variant="quiet" onClick={() => setCapturing(false)}>
            Hủy chụp
          </Button>
        </>
      ) : (
        <div className="portal-form">
          {source && <img className="server-photo" src={source} alt="Ảnh khuôn mặt sinh viên" />}
          <div className="ui-actions">
            <Button
              variant="secondary"
              busy={task.busy}
              onClick={() =>
                task.run(async signal => {
                  const blob = await api.request(path, { blob: true, signal })
                  setSource(URL.createObjectURL(blob))
                  setFile(null)
                  setNote('')
                })
              }
            >
              Tải ảnh hiện tại
            </Button>
            <Button onClick={() => setCapturing(true)}>Chụp ảnh mới</Button>
          </div>
          <Field
            label="Hoặc chọn ảnh JPEG / PNG"
            type="file"
            accept="image/*"
            disabled={task.busy || preparing}
            onChange={async e => {
              const input = e.target
              const next = input.files?.[0]
              if (!next) return
              setPreparing(true)
              task.setError('')
              setNote('')
              setSaved(null)
              try {
                const prepared = await prepareFacePhoto(next)
                setFile(prepared.blob)
                setFileName(prepared.fileName)
                setSource(URL.createObjectURL(prepared.blob))
                setNote(formatOptimizationNote(prepared))
              } catch (err) {
                setFile(null)
                setSource('')
                input.value = ''
                task.setError(err?.message || 'Không đọc được tệp ảnh này.')
              } finally {
                setPreparing(false)
              }
            }}
          />
          {preparing && <p className="ui-hint">Đang tối ưu kích thước ảnh…</p>}
          {note && (
            <p role="status" className="server-feedback" style={{ padding: 0 }}>
              {note}
            </p>
          )}
          <p className="ui-hint">
            Chọn ảnh chân dung rõ một khuôn mặt (hỗ trợ JPEG, PNG, WebP — ảnh lớn sẽ tự động nén gọn
            dưới 5 MB).
          </p>
        </div>
      )}
    </Dialog>
  )
}
