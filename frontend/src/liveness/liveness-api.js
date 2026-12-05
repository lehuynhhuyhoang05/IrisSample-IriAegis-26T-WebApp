// Contract from group 4: main.py @ 38e09e8ed42178456876ef14fef3a14fc46a7b15.
// No group 1 JWT, locally computed verdict, or client-selected threshold.
export const LIVENESS_BASE_URL = import.meta.env?.VITE_LIVENESS_BASE_URL || '/liveness-api'

export async function requestLivenessChallenge({
  signal,
  fetcher = globalThis.fetch,
  baseURL = '/api/v1',
  timeout = 5000,
} = {}) {
  const controller = new AbortController()
  const abort = () => controller.abort(signal?.reason)
  if (signal?.aborted) abort()
  signal?.addEventListener('abort', abort, { once: true })
  const timer = setTimeout(() => controller.abort(), timeout)
  try {
    const response = await fetcher(baseURL.replace(/\/$/, '') + '/liveness/challenge', {
      method: 'POST',
      headers: { Accept: 'application/json' },
      signal: controller.signal,
    })
    if (!response.ok) throw new Error(`Challenge request failed (${response.status})`)
    const data = await response.json()
    if (
      !data ||
      typeof data.challenge_id !== 'string' ||
      !['RB', 'BR'].includes(data.flash_order) ||
      typeof data.signature !== 'string' ||
      !data.signature
    ) {
      throw new Error('Dữ liệu thử thách ánh sáng từ server không hợp lệ.')
    }
    return data
  } finally {
    clearTimeout(timer)
    signal?.removeEventListener('abort', abort)
  }
}

export function appendLivenessChallenge(formData, challenge) {
  if (!formData || !challenge?.challenge_id) return
  formData.set('liveness_challenge_id', challenge.challenge_id)
  if (challenge.flash_order) formData.set('liveness_flash_order', challenge.flash_order)
  if (challenge.signature) formData.set('liveness_signature', challenge.signature)
  if (challenge.observed_order) formData.set('liveness_observed_order', challenge.observed_order)
}

export function validateLivenessResult(data) {
  const score = value =>
    typeof value === 'number' && Number.isFinite(value) && value >= 0 && value <= 1
  if (
    data?.status !== 'success' ||
    typeof data.is_real !== 'boolean' ||
    data.result !== (data.is_real ? 'REAL' : 'FAKE') ||
    !score(data.real_score) ||
    !score(data.spoof_score) ||
    !score(data.threshold_used)
  ) {
    throw new Error('API liveness trả kết quả không hợp lệ. Chưa thể xác nhận liveness.')
  }
  // Scores are rounded by the service; is_real/result are its verdict.
  return Object.freeze({
    status: data.status,
    result: data.result,
    is_real: data.is_real,
    real_score: data.real_score,
    spoof_score: data.spoof_score,
    threshold_used: data.threshold_used,
  })
}

export async function predictLiveness(
  blob,
  { signal, fetcher = globalThis.fetch, baseURL = LIVENESS_BASE_URL, timeout = 20000 } = {}
) {
  if (
    !(blob instanceof Blob) ||
    !['image/jpeg', 'image/png'].includes(blob.type) ||
    !blob.size ||
    blob.size > 5 * 1024 * 1024
  )
    throw new Error('Ảnh gửi liveness phải là JPEG/PNG, tối đa 5 MB.')
  const controller = new AbortController()
  const abort = () => controller.abort(signal?.reason)
  if (signal?.aborted) abort()
  signal?.addEventListener('abort', abort, { once: true })
  let timedOut = false
  const timer = setTimeout(() => {
    timedOut = true
    controller.abort()
  }, timeout)
  try {
    const form = new FormData()
    form.append('file', blob, blob.type === 'image/png' ? 'face.png' : 'face.jpg')
    const response = await fetcher(baseURL.replace(/\/$/, '') + '/api/v1/predict-liveness', {
      method: 'POST',
      headers: { Accept: 'application/json' },
      body: form,
      signal: controller.signal,
    })
    if (signal?.aborted) throw new DOMException('Đã hủy kiểm tra', 'AbortError')
    const data = await response.json().catch(() => null)
    if (signal?.aborted) throw new DOMException('Đã hủy kiểm tra', 'AbortError')
    if (!response.ok) {
      // Gateway/model diagnostics are not user instructions. In particular,
      // Cloudflare may return its English error page as HTML or JSON detail.
      const gateway = [502, 504, 520, 521, 522, 523, 524, 525, 526, 527, 530].includes(
        response.status
      )
      const message = gateway
        ? 'Kết nối đến dịch vụ xác thực bị gián đoạn. Hãy thử lại.'
        : response.status === 503
          ? 'Dịch vụ xác thực tạm thời chưa sẵn sàng. Hãy thử lại sau.'
          : response.status >= 500
            ? 'Dịch vụ xác thực đang gặp lỗi. Hãy thử lại sau.'
            : typeof data?.detail === 'string'
              ? data.detail
              : 'Không gửi được ảnh để xác thực. Hãy thử lại.'
      const failure = new Error(message)
      failure.status = response.status
      throw failure
    }
    return validateLivenessResult(data)
  } catch (error) {
    if (signal?.aborted) throw new DOMException('Đã hủy kiểm tra', 'AbortError')
    if (timedOut)
      throw new Error('Dịch vụ xác thực phản hồi quá lâu. Hãy thử lại.', { cause: error })
    if (error instanceof TypeError)
      throw new Error('Không kết nối được dịch vụ xác thực. Hãy thử lại.', { cause: error })
    throw error
  } finally {
    clearTimeout(timer)
    signal?.removeEventListener('abort', abort)
  }
}
