import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Smartphone } from 'lucide-react'
import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router'
import { api } from '../api/client'
import type { CodeSent } from '../api/types'
import { ErrorText } from '../components/Feedback'
import { useI18n } from '../i18n/context'
import { countdown } from '../lib/format'
import { useSecondsUntil } from '../lib/hooks'
import { challengeStore, type Challenge } from './challenge'
import { StepHeader } from './StepHeader'

export function CodePage() {
  const [challenge, setChallenge] = useState(challengeStore.get)
  if (!challenge) return <Navigate to="/hyr" replace />
  return <CodeForm challenge={challenge} onResent={next => {
    challengeStore.set(next)
    setChallenge(next)
  }} />
}

function CodeForm({ challenge, onResent }: { challenge: Challenge; onResent: (next: Challenge) => void }) {
  const { t } = useI18n()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [code, setCode] = useState('')
  const wait = useSecondsUntil(challenge.resendAt)

  const verify = useMutation({
    mutationFn: (value: string) => api.post('/auth/verify', { challengeId: challenge.challengeId, code: value }),
    onSuccess: async () => {
      queryClient.removeQueries({ queryKey: ['card'] })
      await navigate('/karta', { replace: true })
      challengeStore.clear()
    },
    onError: () => setCode(''),
  })
  const resend = useMutation({
    mutationFn: () => api.post<CodeSent>('/auth/resend', { challengeId: challenge.challengeId }),
    onSuccess: sent => {
      verify.reset()
      setCode('')
      onResent({ ...sent, from: challenge.from })
    },
  })

  return (
    <main className="phone">
      <StepHeader text={t.step(2)} back={challenge.from} language={false} />
      <form className="pad grow form" onSubmit={event => {
        event.preventDefault()
        verify.mutate(code)
      }}>
        <h1 className="display">{t.codeTitle}</h1>
        <p className="muted lead">{t.codeSentBefore}<strong className="ink">{challenge.email}</strong>{t.codeSentAfter}</p>
        <label className="field">
          {t.codeLabel}
          <span className="code-boxes">
            {Array.from({ length: 6 }, (_, i) => (
              <span key={i} className={i === code.length ? 'active' : ''} aria-hidden>{code[i]}</span>
            ))}
            <input
              value={code}
              inputMode="numeric"
              autoComplete="one-time-code"
              autoFocus
              maxLength={6}
              onChange={event => {
                const value = event.target.value.replace(/\D/g, '').slice(0, 6)
                setCode(value)
                if (value.length === 6 && !verify.isPending) verify.mutate(value)
              }}
            />
          </span>
        </label>
        <ErrorText error={verify.error ?? resend.error} />
        <p className="hint">
          {t.notArrived}<br />
          <button type="button" className="link" disabled={wait > 0 || resend.isPending} onClick={() => resend.mutate()}>
            {wait > 0 ? t.resendIn(countdown(wait)) : t.resend}
          </button>
        </p>
        {/* API-ja nuk tregon nëse emaili ka kartë, prandaj rruga tjetër i shfaqet kujtdo që hyn. */}
        {challenge.from === '/hyr' && <Link className="link" to="/regjistrohu">{t.noCard}</Link>}
        <p className="note"><Smartphone size={22} aria-hidden />{t.remembered}</p>
        <div className="bottom">
          <button className="button primary" disabled={code.length < 6 || verify.isPending}>{t.confirm}</button>
          <button type="button" className="link center" onClick={() => navigate(challenge.from)}>{t.changeEmail}</button>
        </div>
      </form>
    </main>
  )
}
