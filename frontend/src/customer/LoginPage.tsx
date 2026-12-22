import { useMutation } from '@tanstack/react-query'
import { Link, useNavigate } from 'react-router'
import { api } from '../api/client'
import type { CodeSent } from '../api/types'
import { ErrorText } from '../components/Feedback'
import { useI18n } from '../i18n/context'
import { challengeStore } from './challenge'
import { StepHeader } from './StepHeader'

export function LoginPage() {
  const { t, language } = useI18n()
  const navigate = useNavigate()
  const login = useMutation({
    mutationFn: (email: FormDataEntryValue | null) => api.post<CodeSent>('/auth/login', { email, language }),
    onSuccess: sent => {
      challengeStore.set({ ...sent, from: '/hyr' })
      navigate('/kodi')
    },
  })
  return (
    <main className="phone">
      <StepHeader text={t.step(1)} back="/" />
      <form className="pad grow form" onSubmit={event => {
        event.preventDefault()
        login.mutate(new FormData(event.currentTarget).get('email'))
      }}>
        <h1 className="display">{t.loginTitle}</h1>
        <p className="muted lead">{t.loginText}</p>
        <label className="field">{t.email}<input name="email" type="email" autoComplete="email" maxLength={254} required /></label>
        <p className="hint">{t.emailHint}</p>
        <div className="bottom">
          <ErrorText error={login.error} />
          <button className="button primary" disabled={login.isPending}>{t.sendCode}</button>
          <Link className="link center" to="/regjistrohu">{t.noCard}</Link>
        </div>
      </form>
    </main>
  )
}
