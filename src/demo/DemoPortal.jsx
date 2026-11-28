import { useEffect, useState } from 'react'
import {
  BookOpen,
  CalendarCheck,
  ClipboardList,
  Database,
  Home as HomeIcon,
  Mail,
  Settings2,
  ShieldCheck,
  UserCircle,
  Users,
} from '../ui/icons.js'
import { Button, Dialog, EmptyState, Notice } from '../ui/index.js'
import { DemoProvider, useDemo } from './data/DemoProvider.jsx'
import { isSuper } from './data/demo-domain.js'
import DemoAuthPage from './auth/DemoAuthPage.jsx'
import { DemoCatalogPage, CourseDetail, PersonDetail } from './catalog/DemoCatalogPage.jsx'
import { DemoAttendancePage } from './attendance/DemoAttendancePage.jsx'
import { DemoHomePage } from './attendance/DemoHomePage.jsx'
import { DemoReportsPage } from './reports/DemoReportsPage.jsx'
import { DemoBackupPage } from './settings/DemoBackupPage.jsx'
import { DemoSettingsPage } from './settings/DemoSettingsPage.jsx'
import { DemoEmailPage } from './reports/DemoEmailPage.jsx'
import { Confirm, go } from './components/DemoControls.jsx'
import PortalShell from '../ui/PortalShell.jsx'
import DemoCheckinTool from './attendance/DemoCheckinTool.jsx'
import DemoBiometricsPage from './settings/DemoBiometricsPage.jsx'

function Content({ path }) {
  const { actor, logout, flash, setFlash } = useDemo(),
    [leaving, setLeaving] = useState(false)
  const [onboarding, setOnboarding] = useState(false)
  useEffect(() => {
    setOnboarding(!!actor?.firstLogin && !actor.photo)
  }, [actor?.id])
  const raw = path.replace(/^#\/?app\/?/, '').split('?'),
    parts = raw[0].split('/'),
    page = parts[0] || 'home',
    id = decodeURIComponent(parts[1] || ''),
    params = new URLSearchParams(raw[1]),
    course = params.get('course')
  useEffect(() => {
    setFlash(null)
  }, [path])
  if (!actor) return <DemoAuthPage page={page} />
  const nav = [
    ['home', 'Hôm nay', HomeIcon],
    ['courses', 'Môn học', BookOpen],
    ['students', 'Sinh viên', Users],
    ['attendance', 'Điểm danh', CalendarCheck],
    ['reports', 'Lịch sử & báo cáo', ClipboardList],
    ['email', 'Email báo cáo', Mail],
    ['mock-attendance', 'Điểm danh thử', CalendarCheck],
    ...(isSuper(actor)
      ? [
          ['admins', 'Quản trị viên', ShieldCheck],
          ['backups', 'Sao lưu', Database],
        ]
      : []),
    ['profile', 'Hồ sơ của tôi', UserCircle],
    ['biometrics', 'Sinh trắc học', ShieldCheck],
    ['settings', 'Thiết lập demo', Settings2],
  ]
  let content
  if (['home', 'login', 'forgot', 'reset', ''].includes(page)) content = <DemoHomePage />
  else if (page === 'courses' && id) content = <CourseDetail key={id} id={id} />
  else if (['students', 'admins'].includes(page) && id)
    content = <PersonDetail key={id} entity={page} id={id} />
  else if (['courses', 'students', 'admins'].includes(page))
    content = <DemoCatalogPage key={page} entity={page} />
  else if (page === 'attendance')
    content = <DemoAttendancePage key={raw[1] || 'all'} initialCourse={course} params={params} />
  else if (page === 'reports')
    content = <DemoReportsPage key={raw[1] || 'all'} initialCourse={course} params={params} />
  else if (page === 'email')
    content = (
      <DemoEmailPage
        key={raw[1] || 'all'}
        initialCourse={course}
        params={new URLSearchParams(raw[1])}
      />
    )
  else if (page === 'mock-attendance') content = <DemoCheckinTool />
  else if (page === 'biometrics') content = <DemoBiometricsPage />
  else if (page === 'backups') content = <DemoBackupPage />
  else if (page === 'settings') content = <DemoSettingsPage />
  else if (page === 'profile') content = <PersonDetail profile entity="admins" id={actor.id} />
  else
    content = (
      <EmptyState
        title="Trang không tồn tại"
        action={<Button onClick={() => go()}>Về hôm nay</Button>}
      />
    )
  return (
    <PortalShell
      items={nav.map(([id, label, icon]) => ({ id, label, icon, href: `#/app/${id}` }))}
      activeId={page}
      actor={actor}
      onLogout={() => setLeaving(true)}
    >
      {flash && <Notice tone={flash.tone} title={flash.text} onDismiss={() => setFlash(null)} />}
      {content}
      {onboarding && (
        <Dialog
          open
          title="Hoàn thiện hồ sơ lần đầu"
          onClose={() => setOnboarding(false)}
          footer={
            <>
              <Button variant="secondary" onClick={() => setOnboarding(false)}>
                Để sau
              </Button>
              <Button
                onClick={() => {
                  setOnboarding(false)
                  go('profile')
                }}
              >
                Cập nhật ngay
              </Button>
            </>
          }
        >
          <p>
            {isSuper(actor)
              ? 'Bổ sung ảnh khuôn mặt trong hồ sơ của bạn.'
              : 'Bổ sung ảnh khuôn mặt và đổi mật khẩu do quản trị viên cấp.'}
          </p>
        </Dialog>
      )}
      {leaving && (
        <Confirm
          title="Đăng xuất khỏi phiên demo?"
          description="Dữ liệu đã lưu vẫn còn trên trình duyệt. Camera sẽ được dừng khi rời màn hình."
          danger={false}
          onClose={() => setLeaving(false)}
          onConfirm={logout}
        />
      )}
    </PortalShell>
  )
}
export default function DemoPortal({ path }) {
  return (
    <DemoProvider>
      <Content path={path} />
    </DemoProvider>
  )
}
