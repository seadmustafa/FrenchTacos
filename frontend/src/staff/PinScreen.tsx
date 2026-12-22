import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Delete } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { api } from '../api/client'
import type { Roster } from '../api/types'
import { Logo } from '../components/Brand'
import { staffError } from './staffError'

const LAST_STAFF = 'ft-last-staff'

export function PinScreen({ roster }: { roster: Roster }) {
  const queryClient = useQueryClient()
  const [staffId, setStaffId] = useState(() => {
    const last = localStorage.getItem(LAST_STAFF)
    return roster.staff.some(s => s.id === last) ? last : roster.staff[0]?.id ?? null
  })
  const [pin, setPin] = useState('')
  const login = useMutation({
    mutationFn: () => api.post('/register/login', { staffId, pin }),
    onSuccess: () => {
      localStorage.setItem(LAST_STAFF, staffId!)
      return queryClient.resetQueries({ queryKey: ['staff-me'] })
    },
    onError: () => setPin(''),
  })
  const press = (digit: string) => {
    login.reset()
    setPin(value => (value + digit).slice(0, 4))
  }

  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if (/^\d$/.test(event.key)) press(event.key)
      if (event.key === 'Backspace') setPin(value => value.slice(0, -1))
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  })

  return (
    <main className="staff-pad grow">
      <header className="staff-top">
        <span><Logo size={22} /><strong>Stafi</strong></span>
        <span className="muted">{roster.registerName}</span>
      </header>
      <h1 className="display">Kush je sot në arkë?</h1>
      <div className="chips" role="group" aria-label="Punonjësi">
        {roster.staff.map(s => (
          <button key={s.id} aria-pressed={s.id === staffId} onClick={() => {
            setStaffId(s.id)
            setPin('')
            login.reset()
          }}>{s.name}</button>
        ))}
      </div>
      {roster.staff.length === 0 && <p className="muted">Pronari duhet të shtojë stafin te Paneli.</p>}
      <p className="muted center-text" role="status">
        {login.error ? <span className="error-text">{staffError(login.error)}</span> : 'Shkruaj PIN-in me 4 shifra'}
      </p>
      <div className="pin-dots" role="img" aria-label={`${pin.length} nga 4 shifra`}>
        {[0, 1, 2, 3].map(i => <span key={i} className={i < pin.length ? 'on' : ''} />)}
      </div>
      <div className="keypad">
        {['1', '2', '3', '4', '5', '6', '7', '8', '9'].map(d => <button key={d} onClick={() => press(d)}>{d}</button>)}
        <span />
        <button onClick={() => press('0')}>0</button>
        <button className="plain" aria-label="Fshi shifrën" onClick={() => setPin(pin.slice(0, -1))}><Delete size={24} aria-hidden /></button>
      </div>
      <button className="button primary" disabled={pin.length < 4 || !staffId || login.isPending} onClick={() => login.mutate()}>Hyr</button>
      <div className="bottom"><Link className="link center" to="/paneli">Pronari? Hap panelin</Link></div>
    </main>
  )
}
