import { useEffect, useState } from 'react'

/** Sekondat që mbeten deri në një çast; 0 kur ka kaluar. */
export function useSecondsUntil(iso: string): number {
  const remaining = () => Math.max(0, Math.ceil((new Date(iso).getTime() - Date.now()) / 1000))
  const [seconds, setSeconds] = useState(remaining)
  useEffect(() => {
    setSeconds(remaining())
    const timer = setInterval(() => setSeconds(remaining()), 500)
    return () => clearInterval(timer)
    // oxlint-disable-next-line react-hooks/exhaustive-deps
  }, [iso])
  return seconds
}

export function useDebounced<T>(value: T, delay = 250): T {
  const [debounced, setDebounced] = useState(value)
  useEffect(() => {
    const timer = setTimeout(() => setDebounced(value), delay)
    return () => clearTimeout(timer)
  }, [value, delay])
  return debounced
}

interface InstallPrompt extends Event {
  prompt: () => Promise<unknown>
}

let installPrompt: InstallPrompt | null = null
window.addEventListener('beforeinstallprompt', event => {
  event.preventDefault()
  installPrompt = event as InstallPrompt
})

export const getInstallPrompt = () => installPrompt
