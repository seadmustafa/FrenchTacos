import { useMutation } from '@tanstack/react-query'
import { Flashlight, Search } from 'lucide-react'
import QrScanner from 'qr-scanner'
import { useEffect, useRef, useState } from 'react'
import { api } from '../api/client'
import type { CustomerCard, StaffMe } from '../api/types'
import { Dialog } from '../components/Dialog'
import { staffError } from './staffError'

interface Props {
  me: StaffMe
  onFound: (card: CustomerCard) => void
  onLogout: () => void
}

export function ScanScreen({ me, onFound, onLogout }: Props) {
  const video = useRef<HTMLVideoElement>(null)
  const scanner = useRef<QrScanner>(null)
  const [camera, setCamera] = useState<'starting' | 'on' | 'off'>('starting')
  const [hasFlash, setHasFlash] = useState(false)
  const [searching, setSearching] = useState(false)

  const lookup = useMutation({
    mutationFn: (query: string) => api.post<CustomerCard>('/staff/cards/lookup', { query }),
    onSuccess: onFound,
  })

  // Një kod i lexuar kërkohet një herë; i njëjti kod provohet sërish vetëm pas 3 sekondash.
  const lastScan = useRef({ value: '', at: 0 })
  const onScan = useRef<(value: string) => void>(() => {})
  useEffect(() => {
    onScan.current = value => {
      const now = Date.now()
      if (lookup.isPending || searching || (lastScan.current.value === value && now - lastScan.current.at < 3000)) return
      lastScan.current = { value, at: now }
      lookup.mutate(value)
    }
  })

  useEffect(() => {
    let active = true
    const instance = new QrScanner(video.current!, result => onScan.current(result.data), {
      returnDetailedScanResult: true,
      preferredCamera: 'environment',
      maxScansPerSecond: 8,
    })
    scanner.current = instance
    instance.start()
      .then(async () => {
        if (!active) return
        setCamera('on')
        const flash = await instance.hasFlash()
        if (active) setHasFlash(flash)
      })
      .catch(() => active && setCamera('off'))
    return () => {
      active = false
      instance.destroy()
    }
  }, [])

  return (
    <main className="staff-pad grow">
      <header className="staff-top">
        <span className="who"><span className="avatar">{me.name.charAt(0)}</span><span><strong>{me.name}</strong><small className="muted">{me.registerName}</small></span></span>
        <button className="link" onClick={onLogout}>Dil</button>
      </header>
      <h1 className="display">Skano kartën e klientit</h1>
      <div className="viewfinder">
        <video ref={video} muted playsInline />
        {camera !== 'off' && <div className="frame" aria-hidden><span /></div>}
        <p role="status">
          {lookup.error && !searching
            ? staffError(lookup.error)
            : camera === 'off'
              ? 'Kamera nuk u hap. Lejoje te shfletuesi, ose kërko kartën me kod.'
              : 'Mbaje kodin QR brenda kornizës'}
        </p>
      </div>
      <div className="scan-actions">
        <button className="button tile" onClick={() => {
          lookup.reset()
          setSearching(true)
        }}><Search size={19} aria-hidden />Kërko me kod ose email</button>
        <button className="button tile" aria-label="Ndiz dritën" disabled={!hasFlash} onClick={() => void scanner.current?.toggleFlash()}>
          <Flashlight size={20} aria-hidden />
        </button>
      </div>
      <p className="register-today bottom">
        <span className="muted">Sot në arkë</span>
        <span><b>{me.stampsToday}</b> vula <span className="muted">/</span> <b className="orange">{me.rewardsToday}</b> falas</span>
      </p>
      {searching && (
        <Dialog title="Kërko kartën" onClose={() => setSearching(false)}>
          <form className="form" onSubmit={event => {
            event.preventDefault()
            lookup.mutate(String(new FormData(event.currentTarget).get('query')))
          }}>
            <label className="field">Kodi ose emaili
              <input name="query" placeholder="FT-7K2Q" autoComplete="off" autoCapitalize="none" maxLength={254} required autoFocus />
            </label>
            {lookup.error && <p className="error-text" role="alert">{staffError(lookup.error)}</p>}
            <button className="button primary" disabled={lookup.isPending}>Gjej kartën</button>
            <button type="button" className="link center" onClick={() => setSearching(false)}>Anulo</button>
          </form>
        </Dialog>
      )}
    </main>
  )
}
