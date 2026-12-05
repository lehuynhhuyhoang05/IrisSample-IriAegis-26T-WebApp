import { useState } from 'react'
import { Button, Field, PageHeader } from '../../ui/index.js'
import { ConnectionForm } from '../auth/ServerAuthPage.jsx'
import { changeMode } from '../../app/data-mode.js'
import { JobProgress } from '../jobs/JobProgress.jsx'

export function ServerSettingsPage() {
  const [jobId, setJobId] = useState(''),
    [watch, setWatch] = useState('')
  return (
    <>
      <PageHeader
        title="Kết nối"
        description="Cấu hình địa chỉ máy chủ API và tra cứu tiến độ tác vụ nền."
      />
      <div className="server-narrow">
        <section className="server-card">
          <h2>Máy chủ API</h2>
          <ConnectionForm />
        </section>
        <section className="server-card">
          <h2>Tra cứu tác vụ</h2>
          <form
            className="portal-form"
            onSubmit={e => {
              e.preventDefault()
              setWatch(jobId.trim())
            }}
          >
            <Field
              label="Mã tác vụ CSV / email"
              placeholder="Nhập mã UUID tác vụ…"
              value={jobId}
              required
              onChange={e => setJobId(e.target.value)}
            />
            <div className="ui-actions">
              <Button variant="secondary" type="submit">
                Xem tiến độ
              </Button>
            </div>
          </form>
          {watch && <JobProgress id={watch} />}
        </section>
        <section className="server-card">
          <h2>Chế độ dữ liệu mẫu</h2>
          <p className="ui-hint" style={{ marginBottom: 12 }}>
            Dùng thử giao diện ngoại tuyến không cần kết nối máy chủ thật.
          </p>
          <div className="ui-actions">
            <Button variant="secondary" onClick={() => changeMode('demo')}>
              Chuyển sang dữ liệu mẫu
            </Button>
          </div>
        </section>
      </div>
    </>
  )
}
