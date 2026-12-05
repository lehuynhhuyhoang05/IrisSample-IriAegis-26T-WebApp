import FullLivenessCamera from '../liveness/FullLivenessCamera.jsx'
import PhotoCamera from './PhotoCamera.jsx'

export default function CameraCapture({
  embedded = false,
  onCapture,
  livenessRequired = false,
  passiveOnly = false,
}) {
  if ((livenessRequired || !embedded) && !passiveOnly)
    return <FullLivenessCamera embedded={embedded} onCapture={onCapture} />
  return (
    <PhotoCamera embedded={embedded} onCapture={onCapture} livenessRequired={livenessRequired} />
  )
}
