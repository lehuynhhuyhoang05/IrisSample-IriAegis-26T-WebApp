import { useEffect, useState } from 'react'
import { Button, Notice } from '../../ui/index.js'
import { useServer } from '../auth/ServerSessionProvider.jsx'
import { RequestError } from '../components/ServerResourceControls.jsx'

const terminal = ['finished', 'failed', 'stopped', 'canceled']

const labels = {
  queued: 'Đang chờ xử lý',
  started: 'Đang xử lý',
  deferred: 'Đang chờ',
  scheduled: 'Đã lên lịch',
  finished: 'Đã xử lý',
  failed: 'Xử lý thất bại',
  stopped: 'Đã dừng',
  canceled: 'Đã hủy',
}

export function JobProgress({ id, onFinished }) {
  const { api } = useServer(),
    [job, setJob] = useState(null),
    [error, setError] = useState(''),
    [retry, setRetry] = useState(0)
  useEffect(() => {
    const controller = new AbortController()
    let timer
    async function poll() {
      try {
        const result = await api.request(`/jobs/${encodeURIComponent(id)}`, {
          signal: controller.signal,
        })
        if (controller.signal.aborted) return
        setJob(result)
        setError('')
        if (result.status === 'finished') onFinished?.(result)
        if (!terminal.includes(result.status)) timer = setTimeout(poll, 2000)
      } catch (failure) {
        if (!controller.signal.aborted) setError(failure.message)
      }
    }
    poll()
    return () => {
      controller.abort()
      clearTimeout(timer)
    }
  }, [api, id, retry, onFinished])
  return (
    <section className="server-job" aria-live="polite">
      <h3>{job ? labels[job.status] || job.status : 'Đang kiểm tra tiến độ…'}</h3>
      <p className="ui-hint">Mã tác vụ: {id}</p>
      <RequestError error={error} />
      {error && (
        <Button variant="secondary" onClick={() => setRetry(value => value + 1)}>
          Kiểm tra lại tác vụ
        </Button>
      )}
      {job?.result && (
        <>
          {Number.isFinite(job.result.imported) && (
            <p>
              {job.result.imported} đã nhập · {job.result.updated ?? 0} cập nhật ·{' '}
              {job.result.skipped ?? 0} bỏ qua
            </p>
          )}
          {Number.isFinite(job.result.sent) && (
            <p>
              {job.result.sent}/{job.result.total_recipients ?? job.result.sent} email đã gửi
              {job.result.failed ? ` · ${job.result.failed} thất bại` : ''}
            </p>
          )}
          {job.result.errors?.length > 0 && (
            <Notice
              tone="warning"
              title={
                job.result.type === 'email_report'
                  ? 'Một số email chưa gửi được'
                  : 'Một số dòng chưa nhập được'
              }
            >
              <span>{job.result.errors.join('; ')}</span>
            </Notice>
          )}
        </>
      )}
      {job && ['failed', 'stopped', 'canceled'].includes(job.status) && (
        <Notice tone="danger">
          Tác vụ chưa hoàn tất. Kiểm tra dữ liệu và liên hệ nhóm server với mã tác vụ ở trên.
        </Notice>
      )}
      {job?.error && (
        <details className="server-filters">
          <summary>Chi tiết lỗi từ server</summary>
          <pre className="server-job-error">{job.error}</pre>
        </details>
      )}
    </section>
  )
}
