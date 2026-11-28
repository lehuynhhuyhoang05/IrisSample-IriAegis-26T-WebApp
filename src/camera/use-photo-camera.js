import { useCallback, useEffect, useRef, useState } from 'react'
import { flushSync } from 'react-dom'
import { FaceDetector, FilesetResolver } from '@mediapipe/tasks-vision'
import { getCoverCrop } from './preview-crop.js'
import { predictLiveness } from '../liveness/liveness-api.js'
import { getLivenessCrop } from '../liveness/liveness-crop.js'
import { detectVisibleFaces } from './visible-face-detection.js'

const WASM = 'https://cdn.jsdelivr.net/npm/@mediapipe/tasks-vision@0.10.21/wasm'
const MODEL =
  'https://storage.googleapis.com/mediapipe-models/face_detector/blaze_face_short_range/float16/1/blaze_face_short_range.tflite'

function cameraError(error) {
  if (!window.isSecureContext)
    return 'Camera cần HTTPS hoặc localhost. Hãy mở lại trang bằng địa chỉ bảo mật.'
  if (error?.name === 'NotAllowedError')
    return 'Quyền camera đã bị từ chối. Hãy cấp quyền trong cài đặt trình duyệt rồi thử lại.'
  if (error?.name === 'NotFoundError') return 'Không tìm thấy camera trên thiết bị này.'
  if (error?.name === 'NotReadableError')
    return 'Camera đang bận hoặc không thể truy cập. Hãy đóng ứng dụng khác và thử lại.'
  return 'Không thể mở camera. Hãy kiểm tra thiết bị và thử lại.'
}

export function usePhotoCamera(needsLiveness) {
  const videoRef = useRef(null)
  const streamRef = useRef(null)
  const detectorRef = useRef(null)
  const timerRef = useRef(null)
  const sessionRef = useRef(0)
  const faceRef = useRef(null)
  const checkRef = useRef(null)
  const uploadRef = useRef(null)
  const detectionCanvasRef = useRef(null)
  const [camera, setCamera] = useState('idle')
  const [face, setFace] = useState('idle')
  const [count, setCount] = useState(0)
  const [faceBoxes, setFaceBoxes] = useState([])
  const [showFaces, setShowFaces] = useState(false)
  const [photo, setPhoto] = useState(null)
  const [error, setError] = useState('')
  const [interrupted, setInterrupted] = useState(false)
  const [liveness, setLiveness] = useState(null)

  const stop = useCallback(() => {
    sessionRef.current += 1
    checkRef.current?.abort()
    checkRef.current = null
    uploadRef.current = null
    faceRef.current = null
    detectionCanvasRef.current = null
    setFaceBoxes([])
    setLiveness(null)
    clearTimeout(timerRef.current)
    streamRef.current?.getTracks().forEach(track => track.stop())
    streamRef.current = null
    if (videoRef.current) {
      videoRef.current.srcObject = null
      videoRef.current.style.visibility = ''
    }
    detectorRef.current?.close()
    detectorRef.current = null
    setCamera('idle')
    setFace('idle')
    setCount(0)
    setInterrupted(false)
  }, [])

  useEffect(
    () => () => {
      stop()
    },
    [stop]
  )

  useEffect(() => {
    const resumeVideo = () => {
      const video = videoRef.current
      const stream = streamRef.current
      if (document.hidden || !video || !stream) return
      if (!stream.getVideoTracks().some(track => track.readyState === 'live')) {
        stop()
        setError('Camera đã dừng khi bạn rời trang. Hãy bấm Bật camera để tiếp tục.')
        return
      }
      video
        .play()
        .then(() => setInterrupted(false))
        .catch(() => {
          if (streamRef.current === stream) setInterrupted(true)
        })
    }
    const video = videoRef.current
    document.addEventListener('visibilitychange', resumeVideo)
    window.addEventListener('pageshow', resumeVideo)
    video?.addEventListener('webkitendfullscreen', resumeVideo)
    video?.addEventListener('pause', resumeVideo)
    return () => {
      document.removeEventListener('visibilitychange', resumeVideo)
      window.removeEventListener('pageshow', resumeVideo)
      video?.removeEventListener('webkitendfullscreen', resumeVideo)
      video?.removeEventListener('pause', resumeVideo)
    }
  }, [stop])

  const start = async () => {
    stop()
    const session = sessionRef.current
    setPhoto(null)
    setError('')
    setCamera('loading')
    try {
      if (!navigator.mediaDevices?.getUserMedia) throw new Error('unavailable')
      const stream = await navigator.mediaDevices.getUserMedia({
        audio: false,
        video: { facingMode: 'user', width: { ideal: 1280 }, height: { ideal: 720 } },
      })
      if (session !== sessionRef.current) {
        stream.getTracks().forEach(track => track.stop())
        return
      }
      streamRef.current = stream
      stream.getVideoTracks().forEach(track => {
        track.addEventListener('mute', () => {
          if (streamRef.current === stream) setInterrupted(true)
        })
        track.addEventListener('unmute', () => {
          if (streamRef.current === stream) setInterrupted(false)
        })
      })
      stream.getVideoTracks().forEach(track =>
        track.addEventListener(
          'ended',
          () => {
            if (streamRef.current !== stream) return
            stop()
            setError('Camera đã ngừng hoạt động. Hãy bấm Bật camera để thử lại.')
          },
          { once: true }
        )
      )
      const video = videoRef.current
      // Safari cần phần tử video hiển thị trong trang trước khi phát inline.
      video.setAttribute('playsinline', '')
      video.setAttribute('webkit-playsinline', '')
      video.muted = true
      video.style.visibility = 'visible'
      video.srcObject = stream
      flushSync(() => setCamera('active'))
      await video.play()
      if (session !== sessionRef.current) return
      setFace('loading')
      try {
        const vision = await FilesetResolver.forVisionTasks(WASM)
        const detector = await FaceDetector.createFromOptions(vision, {
          baseOptions: { modelAssetPath: MODEL },
          runningMode: 'VIDEO',
          minDetectionConfidence: 0.5,
        })
        if (session !== sessionRef.current) {
          detector.close()
          return
        }
        detectorRef.current = detector
        const scan = () => {
          if (session !== sessionRef.current || !videoRef.current || !detectorRef.current) return
          try {
            if (!document.hidden && !videoRef.current.paused && videoRef.current.readyState >= 2) {
              detectionCanvasRef.current ||= document.createElement('canvas')
              const detections = detectVisibleFaces(
                detectorRef.current,
                videoRef.current,
                detectionCanvasRef.current
              )
              faceRef.current = {
                detections,
                at: performance.now(),
                width: videoRef.current.videoWidth,
                height: videoRef.current.videoHeight,
              }
              setFaceBoxes(detections)
              setCount(detections.length)
              setFace(detections.length ? 'found' : 'searching')
            }
            timerRef.current = setTimeout(scan, 250)
          } catch {
            faceRef.current = null
            setFaceBoxes([])
            setCount(0)
            setFace('error')
          }
        }
        scan()
      } catch {
        if (session === sessionRef.current) setFace('error')
      }
    } catch (err) {
      if (session !== sessionRef.current) return
      stop()
      setError(cameraError(err))
    }
  }

  async function checkPhoto(blob) {
    checkRef.current?.abort()
    const controller = new AbortController(),
      session = sessionRef.current
    checkRef.current = controller
    setLiveness({ state: 'checking' })
    try {
      const result = await predictLiveness(blob, { signal: controller.signal })
      if (
        session !== sessionRef.current ||
        checkRef.current !== controller ||
        controller.signal.aborted
      )
        return
      setLiveness({ state: result.is_real ? 'real' : 'fake', result })
    } catch (failure) {
      if (
        session !== sessionRef.current ||
        checkRef.current !== controller ||
        controller.signal.aborted
      )
        return
      setLiveness({ state: 'error', error: failure.message })
    }
  }

  const capture = () => {
    const video = videoRef.current
    if (!video?.videoWidth || !video?.videoHeight) {
      setError('Camera chưa sẵn sàng. Hãy thử chụp lại.')
      return
    }
    const track = streamRef.current?.getVideoTracks()[0]
    if (!track || track.readyState !== 'live' || track.muted || video.paused) {
      setInterrupted(true)
      setError('Hình ảnh camera đang bị gián đoạn. Hãy mở lại camera trước khi chụp.')
      return
    }
    if (!video.clientWidth || !video.clientHeight) {
      setError('Khung camera chưa sẵn sàng. Hãy thử lại.')
      return
    }
    let uploadCanvas
    if (needsLiveness) {
      // Recheck this exact frame, rather than crop a location from an old scan.
      try {
        if (!detectorRef.current) throw new Error('Detector unavailable')
        detectionCanvasRef.current ||= document.createElement('canvas')
        const detections = detectVisibleFaces(
          detectorRef.current,
          video,
          detectionCanvasRef.current
        )
        faceRef.current = {
          detections,
          at: performance.now(),
          width: video.videoWidth,
          height: video.videoHeight,
        }
        setFaceBoxes(detections)
        setCount(detections.length)
        setFace(detections.length ? 'found' : 'searching')
      } catch {
        faceRef.current = null
        setError('Không kiểm tra được vị trí khuôn mặt. Hãy mở lại camera.')
        return
      }
      const found = faceRef.current
      if (
        !found ||
        found.detections.length !== 1 ||
        performance.now() - found.at > 1000 ||
        found.width !== video.videoWidth ||
        found.height !== video.videoHeight
      ) {
        setError('Cần đúng một khuôn mặt rõ trong camera trước khi chụp để gửi liveness.')
        return
      }
      try {
        const crop = getLivenessCrop(
          found.detections[0].boundingBox,
          video.videoWidth,
          video.videoHeight
        )
        uploadCanvas = document.createElement('canvas')
        uploadCanvas.width = crop.width
        uploadCanvas.height = crop.height
        // Preserve the original orientation and surroundings for group 4's 2.7 model.
        uploadCanvas
          .getContext('2d')
          .drawImage(video, crop.x, crop.y, crop.width, crop.height, 0, 0, crop.width, crop.height)
      } catch (failure) {
        setError(failure.message)
        return
      }
    }
    const crop = getCoverCrop(
      video.videoWidth,
      video.videoHeight,
      video.clientWidth,
      video.clientHeight
    )
    const canvas = document.createElement('canvas')
    canvas.width = crop.width
    canvas.height = crop.height
    const ctx = canvas.getContext('2d')
    ctx.translate(canvas.width, 0)
    ctx.scale(-1, 1)
    ctx.drawImage(video, crop.x, crop.y, crop.width, crop.height, 0, 0, canvas.width, canvas.height)
    const image = canvas.toDataURL('image/jpeg', 0.92)
    stop()
    setError('')
    setPhoto(image)
    if (uploadCanvas) {
      const session = sessionRef.current
      setLiveness({ state: 'checking' })
      uploadCanvas.toBlob(
        blob => {
          if (session !== sessionRef.current) return
          if (!blob) {
            setLiveness({
              state: 'error',
              error: 'Không tạo được file ảnh gửi liveness. Hãy chụp lại.',
            })
            return
          }
          uploadRef.current = blob
          checkPhoto(blob)
        },
        'image/jpeg',
        0.92
      )
    }
  }

  return {
    videoRef,
    camera,
    face,
    count,
    faceBoxes,
    showFaces,
    setShowFaces,
    photo,
    error,
    setError,
    interrupted,
    liveness,
    start,
    stop,
    capture,
    retryUpload: uploadRef.current ? () => checkPhoto(uploadRef.current) : null,
  }
}
