import { useState } from 'react'
import { Button, Field, PageHeader } from '../../ui/index.js'
import { useTask } from '../../shared/use-task.js'
import { useServer } from './ServerSessionProvider.jsx'
import { RequestError, Unavailable } from '../components/ServerResourceControls.jsx'
import { changePasswordBody } from '../api/api-contract.js'

export function ServerProfilePage({ required = false }) {
  const { actor, api, clearSession } = useServer(),
    task = useTask()
  const [current, setCurrent] = useState(''),
    [next, setNext] = useState(''),
    [repeat, setRepeat] = useState('')
  return (
    <>
      <PageHeader title={required ? 'Đổi mật khẩu lần đầu' : 'Hồ sơ của tôi'} />
      <div className="server-narrow">
        <section className="server-card">
          <h2>Thông tin tài khoản</h2>
          <dl className="server-details">
            <div>
              <dt>Họ tên</dt>
              <dd>{actor.full_name}</dd>
            </div>
            <div>
              <dt>Email</dt>
              <dd>{actor.email}</dd>
            </div>
            <div>
              <dt>Vai trò</dt>
              <dd>{actor.role === 'SUPER_ADMIN' ? 'Super Admin' : 'Giảng viên'}</dd>
            </div>
          </dl>
        </section>
        <section className="server-card">
          <h2>Đổi mật khẩu</h2>
          <form
            className="portal-form"
            onSubmit={e => {
              e.preventDefault()
              task.run(async signal => {
                if (next !== repeat) throw new Error('Hai mật khẩu mới không khớp.')
                await api.request('/auth/change-password', {
                  method: 'POST',
                  signal,
                  body: changePasswordBody(current, next, repeat),
                })
                clearSession()
              })
            }}
          >
            <RequestError error={task.error} />
            <Field
              label="Mật khẩu hiện tại"
              type="password"
              autoComplete="current-password"
              required
              value={current}
              onChange={e => setCurrent(e.target.value)}
            />
            <Field
              label="Mật khẩu mới"
              type="password"
              autoComplete="new-password"
              minLength={6}
              required
              value={next}
              onChange={e => setNext(e.target.value)}
            />
            <Field
              label="Nhập lại mật khẩu mới"
              type="password"
              autoComplete="new-password"
              required
              value={repeat}
              onChange={e => setRepeat(e.target.value)}
            />
            <div className="ui-actions">
              <Button type="submit" busy={task.busy}>
                Đổi mật khẩu và đăng nhập lại
              </Button>
            </div>
          </form>
        </section>
        <Unavailable title="Lưu ý về thông tin hồ sơ">
          Thông tin tài khoản do quản trị hệ thống cấp. Bạn có thể đổi mật khẩu trực tiếp ở mục phía
          trên.
        </Unavailable>
      </div>
    </>
  )
}
