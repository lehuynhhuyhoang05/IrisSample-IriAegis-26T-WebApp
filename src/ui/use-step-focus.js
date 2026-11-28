import { useEffect, useRef } from 'react'

export function useStepFocus(step) {
  const ref = useRef(null)
  useEffect(() => {
    ref.current?.focus({ preventScroll: true })
    ref.current?.scrollIntoView({ block: 'start' })
  }, [step])
  return ref
}
