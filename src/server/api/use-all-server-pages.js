import { useCallback, useEffect, useState } from 'react'
import { useServer } from '../auth/ServerSessionProvider.jsx'
import { readAllPages } from './pagination.js'

export function useAllServerPages(path, rowKey) {
  const { api } = useServer()
  const [result, setResult] = useState({
    path: '',
    revision: -1,
    data: null,
    loading: false,
    error: '',
  })
  const [revision, setRevision] = useState(0)
  const reload = useCallback(() => setRevision(value => value + 1), [])
  useEffect(() => {
    if (!path) return
    const controller = new AbortController()
    setResult({ path, revision, data: null, loading: true, error: '' })
    readAllPages(api, path, { signal: controller.signal, rowKey })
      .then(data => {
        if (!controller.signal.aborted)
          setResult({ path, revision, data, loading: false, error: '' })
      })
      .catch(error => {
        if (!controller.signal.aborted)
          setResult({ path, revision, data: null, loading: false, error: error.message })
      })
    return () => controller.abort()
  }, [api, path, rowKey, revision])
  // A reload is pending immediately, before the effect starts. Do not expose the
  // previous receipt list as fresh or depend on an intermediate loading render.
  return {
    ...(result.path === path && result.revision === revision
      ? result
      : { data: null, loading: !!path, error: '' }),
    reload,
  }
}
