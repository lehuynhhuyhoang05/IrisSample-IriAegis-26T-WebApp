const MAX_RAW_BYTES = 25 * 1024 * 1024
const TARGET_MAX_BYTES = 4.5 * 1024 * 1024
const MAX_DIMENSION = 1600
const QUALITIES = [0.9, 0.82, 0.72, 0.6]

const IMAGE_EXT_RE = /\.(jpe?g|png|webp|avif|bmp|gif|jfif)$/i

export function formatBytes(bytes) {
  if (!Number.isFinite(bytes) || bytes < 0) return '0 B'
  if (bytes >= 1024 * 1024) return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
  if (bytes >= 1024) return `${Math.round(bytes / 1024)} KB`
  return `${bytes} B`
}

export function formatOptimizationNote(prepared) {
  if (!prepared?.optimized) return ''
  if (prepared.finalSize < prepared.originalSize) {
    return `Đã tự tối ưu ảnh (${formatBytes(prepared.originalSize)} → ${formatBytes(prepared.finalSize)}) để tải nhanh và nhận diện chính xác.`
  }
  const dims = prepared.width && prepared.height ? `${prepared.width}×${prepared.height}, ` : ''
  return `Đã chuẩn hóa ảnh JPEG (${dims}${formatBytes(prepared.finalSize)}) sẵn sàng tải lên.`
}

export function detectMagicMime(buffer) {
  const bytes = new Uint8Array(buffer)
  if (bytes.length >= 3 && bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff)
    return 'image/jpeg'
  if (
    bytes.length >= 8 &&
    bytes[0] === 0x89 &&
    bytes[1] === 0x50 &&
    bytes[2] === 0x4e &&
    bytes[3] === 0x47 &&
    bytes[4] === 0x0d &&
    bytes[5] === 0x0a &&
    bytes[6] === 0x1a &&
    bytes[7] === 0x0a
  )
    return 'image/png'
  return ''
}

export function isSupportedImageFile(file) {
  if (!file) return false
  if (typeof file.type === 'string' && file.type.startsWith('image/')) return true
  if (typeof file.name === 'string' && IMAGE_EXT_RE.test(file.name)) return true
  return false
}

export function computeScaledSize(width, height, maxDimension = MAX_DIMENSION) {
  if (!width || !height) return { width: maxDimension, height: maxDimension, scaled: false }
  const longest = Math.max(width, height)
  if (longest <= maxDimension) return { width, height, scaled: false }
  const ratio = maxDimension / longest
  return {
    width: Math.max(1, Math.round(width * ratio)),
    height: Math.max(1, Math.round(height * ratio)),
    scaled: true,
  }
}

async function decodeImage(file) {
  if (typeof createImageBitmap === 'function') {
    try {
      const bitmap = await createImageBitmap(file)
      return {
        width: bitmap.width,
        height: bitmap.height,
        draw: (ctx, w, h) => ctx.drawImage(bitmap, 0, 0, w, h),
        close: () => bitmap.close?.(),
      }
    } catch {
      /* Fall back to HTMLImageElement for formats createImageBitmap cannot decode. */
    }
  }
  const url = URL.createObjectURL(file)
  try {
    const img = await new Promise((resolve, reject) => {
      const el = new Image()
      el.onload = () => resolve(el)
      el.onerror = () => reject(new Error('Không đọc được định dạng ảnh này.'))
      el.src = url
    })
    return {
      width: img.naturalWidth || img.width,
      height: img.naturalHeight || img.height,
      draw: (ctx, w, h) => ctx.drawImage(img, 0, 0, w, h),
      close: () => {},
    }
  } finally {
    URL.revokeObjectURL(url)
  }
}

function canvasToBlob(canvas, quality) {
  return new Promise((resolve, reject) => {
    canvas.toBlob(
      blob => {
        if (blob) resolve(blob)
        else reject(new Error('Không nén được ảnh trên trình duyệt này.'))
      },
      'image/jpeg',
      quality
    )
  })
}

/**
 * Validates and, when needed, resizes/converts a user-picked image into a crisp JPEG
 * under 5 MB and 1600px max dimension so high-res phone portraits, >5MB photos,
 * WebP/AVIF files, and misnamed images always upload cleanly to PhotoNormalizer.
 */
export async function prepareFacePhoto(file) {
  if (!isSupportedImageFile(file)) {
    throw new Error('Chỉ hỗ trợ tệp ảnh (JPEG, PNG, WebP…).')
  }
  if (file.size === 0) {
    throw new Error('Tệp ảnh trống, vui lòng chọn ảnh khác.')
  }
  if (file.size > MAX_RAW_BYTES) {
    throw new Error(`Ảnh quá lớn (${formatBytes(file.size)}). Vui lòng chọn ảnh dưới 25 MB.`)
  }

  const head = await file.slice(0, 12).arrayBuffer()
  const magicMime = detectMagicMime(head)
  const declaredMatchesMagic =
    magicMime !== '' && magicMime.toLowerCase() === (file.type || '').toLowerCase()

  const decoded = await decodeImage(file)
  try {
    const { width, height, scaled } = computeScaledSize(decoded.width, decoded.height)
    const needsOptimization = !declaredMatchesMagic || scaled || file.size > TARGET_MAX_BYTES

    if (!needsOptimization) {
      return {
        blob: file,
        fileName: magicMime === 'image/png' ? 'face.png' : 'face.jpg',
        width: decoded.width,
        height: decoded.height,
        originalSize: file.size,
        finalSize: file.size,
        optimized: false,
      }
    }

    const canvas = document.createElement('canvas')
    canvas.width = width
    canvas.height = height
    const ctx = canvas.getContext('2d')
    if (!ctx) throw new Error('Trình duyệt không hỗ trợ xử lý ảnh.')
    ctx.fillStyle = '#ffffff'
    ctx.fillRect(0, 0, width, height)
    decoded.draw(ctx, width, height)

    let blob = null
    for (const q of QUALITIES) {
      blob = await canvasToBlob(canvas, q)
      if (blob.size <= TARGET_MAX_BYTES) break
    }
    if (!blob || blob.size > 5 * 1024 * 1024) {
      throw new Error('Ảnh vẫn vượt quá 5 MB sau khi nén. Vui lòng chọn ảnh khác nhỏ hơn.')
    }
    return {
      blob,
      fileName: 'face.jpg',
      width,
      height,
      originalSize: file.size,
      finalSize: blob.size,
      optimized: true,
    }
  } finally {
    decoded.close()
  }
}
