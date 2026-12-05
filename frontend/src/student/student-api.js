import { readBaseURL } from '../server/api/api-config.js'

const STORAGE_KEY = 'aegis.student-session'

export function readStudentSession() {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY) || 'null')
  } catch {
    return null
  }
}

export function saveStudentSession(session) {
  try {
    if (session) localStorage.setItem(STORAGE_KEY, JSON.stringify(session))
    else localStorage.removeItem(STORAGE_KEY)
  } catch {
    /* Storage unavailable. */
  }
}

export async function studentRequest(path, { method = 'GET', body, token, signal } = {}) {
  const base = readBaseURL().replace(/\/+$/, '')
  const headers = { Accept: 'application/json' }
  if (token) headers.Authorization = `Bearer ${token}`
  let payload = body
  if (body && !(body instanceof FormData)) {
    headers['Content-Type'] = 'application/json'
    payload = JSON.stringify(body)
  }
  const response = await fetch(`${base}${path}`, {
    method,
    headers,
    body: payload,
    signal,
  })
  const text = await response.text()
  let data
  try {
    data = text ? JSON.parse(text) : null
  } catch {
    data = null
  }
  if (!response.ok) {
    const message =
      data?.error?.message || data?.detail || `Yêu cầu thất bại (HTTP ${response.status}).`
    const err = new Error(message)
    err.status = response.status
    err.code = data?.error?.code || 'HTTP_ERROR'
    throw err
  }
  return data
}
