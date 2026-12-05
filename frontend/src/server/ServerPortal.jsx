import { useEffect, useRef, useState } from 'react'
import {
  BookOpen,
  CalendarCheck,
  ClipboardList,
  Home,
  Mail,
  Settings2,
  ShieldCheck,
  UserCircle,
  Users,
} from '../ui/icons.js'
import { Button, Dialog, LoadingState, PageHeader } from '../ui/index.js'
import PortalShell from '../ui/PortalShell.jsx'
import { useTask } from '../shared/use-task.js'
import { ServerSessionProvider, useServer } from './auth/ServerSessionProvider.jsx'
import ServerAuthPage from './auth/ServerAuthPage.jsx'
import { ServerCatalogPage } from './catalog/ServerCatalogPage.jsx'
import { ServerDetailPage } from './catalog/ServerDetailPage.jsx'
import { ServerAttendancePage } from './attendance/ServerAttendancePage.jsx'
import { ServerReportsPage } from './reports/ServerReportsPage.jsx'
import { ServerEmailPage } from './email/ServerEmailPage.jsx'
import { ServerHomePage } from './catalog/ServerHomePage.jsx'
import { ServerProfilePage } from './auth/ServerProfilePage.jsx'
import { ServerSettingsPage } from './settings/ServerSettingsPage.jsx'
import { RequestError, Unavailable } from './components/ServerResourceControls.jsx'
import './server.css'

function Content({ path }) {
  const { actor, restoring, logout, clearSession } = useServer(),
    task = useTask(),
    [leaving, setLeaving] = useState(false),
    main = useRef(null)
  const [route, query = ''] = path.replace(/^#\/?app\/?/, '').split('?'),
    [page = 'home', rawId] = route.split('/'),
    params = new URLSearchParams(query)
  let id = ''
  try {
    id = decodeURIComponent(rawId || '')
  } catch {
    /* Invalid route is handled as missing record. */
  }
  useEffect(() => {
    main.current?.querySelector('h1')?.focus({ preventScroll: true })
    window.scrollTo(0, 0)
  }, [path, actor])
  if (restoring)
    return (
      <div className="aegis-ui">
        <LoadingState label="Đang khôi phục phiên đăng nhập…" />
      </div>
    )
  if (!actor) return <ServerAuthPage key={page} page={page} />
  const nav = [
    ['home', 'Môn phụ trách', Home],
    ['courses', 'Môn học', BookOpen],
    ['students', 'Sinh viên', Users],
    ['attendance', 'Điểm danh', CalendarCheck],
    ['reports', 'Lịch sử & báo cáo', ClipboardList],
    ['email', 'Email báo cáo', Mail],
    ['admins', actor.role === 'SUPER_ADMIN' ? 'Quản trị viên' : 'Tài khoản quản trị', ShieldCheck],
    ['profile', 'Hồ sơ của tôi', UserCircle],
    ['settings', 'Kết nối', Settings2],
  ]
  let content
  if (actor.is_first_login === 1) content = <ServerProfilePage required />
  else if (['courses', 'students', 'admins'].includes(page))
    content = id ? (
      <ServerDetailPage key={`${page}-${id}`} entity={page} id={id} params={params} />
    ) : (
      <ServerCatalogPage key={page} entity={page} params={params} />
    )
  else if (page === 'attendance')
    content = <ServerAttendancePage key={params.get('course') || ''} params={params} />
  else if (page === 'reports') content = <ServerReportsPage key={query} params={params} />
  else if (page === 'email') content = <ServerEmailPage key={query} params={params} />
  else if (page === 'profile') content = <ServerProfilePage />
  else if (page === 'settings') content = <ServerSettingsPage />
  else if (['home', 'login', 'forgot', 'reset', ''].includes(page)) content = <ServerHomePage />
  else
    content = (
      <>
        <PageHeader title="Chức năng chưa khả dụng" />
        <Unavailable title="Chưa có API tương ứng">
          Sao lưu/khôi phục, mống mắt và một số thao tác quản trị chưa có hợp đồng Web REST. Các
          thao tác này sẽ được bổ sung khi có hợp đồng API phù hợp.
        </Unavailable>
      </>
    )
  return (
    <PortalShell
      mode="server"
      items={nav.map(([id, label, icon]) => ({ id, label, icon, href: `#/app/${id}` }))}
      activeId={page}
      actor={{ ...actor, name: actor.full_name }}
      onLogout={() => {
        task.setError('')
        setLeaving(true)
      }}
    >
      <div ref={main} key={page}>
        {content}
      </div>
      {leaving && (
        <Dialog
          open
          title="Đăng xuất?"
          onClose={() => {
            if (!task.busy) setLeaving(false)
          }}
          footer={
            <>
              <Button variant="secondary" disabled={task.busy} onClick={() => setLeaving(false)}>
                Hủy
              </Button>
              <Button busy={task.busy} onClick={() => task.run(logout)}>
                Đăng xuất
              </Button>
            </>
          }
        >
          <RequestError error={task.error} />
          {task.error && (
            <>
              <p>
                Chưa xác nhận thu hồi token trên server. Bạn vẫn có thể xóa phiên khỏi trình duyệt
                này.
              </p>
              <Button variant="secondary" onClick={clearSession}>
                Chỉ xóa phiên trên thiết bị
              </Button>
            </>
          )}
        </Dialog>
      )}
    </PortalShell>
  )
}
export default function ServerPortal({ path }) {
  return (
    <ServerSessionProvider>
      <Content path={path} />
    </ServerSessionProvider>
  )
}
