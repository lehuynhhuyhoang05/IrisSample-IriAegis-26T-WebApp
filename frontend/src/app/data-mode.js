export function readMode() {
  try {
    return localStorage.getItem('aegis.data-mode') || import.meta.env?.VITE_DATA_MODE || 'server'
  } catch {
    return 'server'
  }
}

export function changeMode(mode) {
  localStorage.setItem('aegis.data-mode', mode)
  window.location.hash = '/app/login'
  window.location.reload()
}
