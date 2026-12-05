import DemoPortal from '../demo/DemoPortal.jsx'
import ServerPortal from '../server/ServerPortal.jsx'
import { readMode } from './data-mode.js'

export default function PortalRouter({ path }) {
  return readMode() === 'demo' ? <DemoPortal path={path} /> : <ServerPortal path={path} />
}
