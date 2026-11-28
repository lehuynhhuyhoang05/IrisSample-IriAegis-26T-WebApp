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
      <PageHeader title="Kết nối" />
      <div className="server-narrow">
        <ConnectionForm />
        <section className="server-section">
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
              value={jobId}
              required
              onChange={e => setJobId(e.target.value)}
            />
            <Button variant="secondary" type="submit">
              Xem tiến độ
            </Button>
          </form>
          {watch && <JobProgress id={watch} />}
        </section>
        <section className="server-section">
          <h2>Dữ liệu mẫu</h2>
          <Button variant="secondary" onClick={() => changeMode('demo')}>
            Chuyển sang dữ liệu mẫu
          </Button>
        </section>
      </div>
    </>
  )
}
