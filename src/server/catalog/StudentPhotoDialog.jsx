import { useEffect, useState } from 'react'
import { Button, Dialog, Field } from '../../ui/index.js'
import CameraCapture from '../../camera/CameraCapture.jsx'
import { useTask } from '../../shared/use-task.js'
import { useServer } from '../auth/ServerSessionProvider.jsx'
import { RequestError } from '../components/ServerResourceControls.jsx'

export function StudentPhotoDialog({ id, onClose }) {
  const { api } = useServer(),
    task = useTask()
  const [source, setSource] = useState(''),
    [capturing, setCapturing] = useState(false),
    [file, setFile] = useState(null),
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
        if (!task.busy) onClose()
      }}
      footer={
        <>
          <Button variant="secondary" onClick={onClose} disabled={task.busy}>
            Đóng
          </Button>
          <Button
            disabled={!file || capturing}
            busy={task.busy}
            onClick={() =>
              task.run(async signal => {
                const body = new FormData()
                body.set('file', file, file.type === 'image/png' ? 'face.png' : 'face.jpg')
                const result = await api.request(path, { method: 'POST', body, signal })
                setSaved(result || {})
                setFile(null)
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
            <p className="ui-hint">
              Đã trích xuất mẫu khuôn mặt 192 chiều ({saved.model_version}).
            </p>
          )}
          {saved.face_enrolled === false && saved.face_warning && (
            <p className="ui-hint">
              Ảnh hồ sơ đã lưu nhưng chưa tạo được mẫu nhận diện: {saved.face_warning}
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
              setSource(image)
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
            accept="image/jpeg,image/png"
            onChange={e => {
              const next = e.target.files?.[0]
              if (!next) return
              if (!['image/jpeg', 'image/png'].includes(next.type) || next.size > 5 * 1024 * 1024) {
                task.setError('Chọn ảnh JPEG/PNG tối đa 5 MB.')
                return
              }
              task.setError('')
              setFile(next)
              setSource(URL.createObjectURL(next))
              setSaved(null)
            }}
          />
          <p className="ui-hint">
            Khi lưu ảnh rõ một khuôn mặt, server tự trích xuất mẫu 192 chiều để đối sánh 1:1 lúc
            điểm danh.
          </p>
        </div>
      )}
    </Dialog>
  )
}
