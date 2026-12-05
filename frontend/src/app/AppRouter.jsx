import { lazy, Suspense, useEffect, useState } from 'react'
import CameraCapture from '../camera/CameraCapture.jsx'
import '../ui/tokens.css'
import '../ui/ui.css'
import '../styles/portal.css'
import '../styles/portal-mobile.css'
import '../styles/portal-workspace.css'

const Showcase = import.meta.env.DEV ? lazy(() => import('../showcase/Showcase.jsx')) : null
const PortalRouter = lazy(() => import('./PortalRouter.jsx'))
const StudentPortal = lazy(() => import('../student/StudentPortal.jsx'))
const PublicCheckinPage = lazy(() => import('../student/PublicCheckinPage.jsx'))

export default function AppRouter() {
  const [path, setPath] = useState(window.location.hash)
  useEffect(() => {
    const change = () => {
      setPath(window.location.hash)
      window.scrollTo(0, 0)
    }
    window.addEventListener('hashchange', change)
    return () => window.removeEventListener('hashchange', change)
  }, [])
  if (Showcase && path.startsWith('#/ui-kit'))
    return (
      <Suspense fallback={<p role="status">Đang mở thư viện giao diện…</p>}>
        <Showcase path={path} />
      </Suspense>
    )
  if (path.startsWith('#/student'))
    return (
      <Suspense fallback={<p role="status">Đang mở Cổng Sinh viên…</p>}>
        <StudentPortal path={path} />
      </Suspense>
    )
  if (path.startsWith('#/checkin'))
    return (
      <Suspense fallback={<p role="status">Đang mở trang điểm danh QR…</p>}>
        <PublicCheckinPage path={path} />
      </Suspense>
    )
  if (path.startsWith('#/camera')) {
    const passiveOnly = path.startsWith('#/camera/passive')
    return <CameraCapture key={passiveOnly ? 'passive' : 'full'} passiveOnly={passiveOnly} />
  }
  return (
    <Suspense fallback={<p role="status">Đang mở không gian quản lý…</p>}>
      <PortalRouter path={path || '#/app'} />
    </Suspense>
  )
}
