import { useMutation } from '@tanstack/react-query'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { api } from '../api/client'
import type { CodeSent } from '../api/types'
import { ErrorText } from '../components/Feedback'
import { useI18n } from '../i18n/context'
import { challengeStore } from './challenge'
import { StepHeader } from './StepHeader'

export function RegisterPage() {
  const { t, language } = useI18n()
  const navigate = useNavigate()
  const register = useMutation({
    mutationFn: (form: FormData) => api.post<CodeSent>('/auth/register', {
      name: form.get('name'),
      email: form.get('email'),
      ageConfirmed: form.has('age'),
      termsAccepted: form.has('terms'),
      marketingOptIn: form.has('marketing'),
      language,
    }),
    onSuccess: sent => {
      challengeStore.set({ ...sent, from: '/regjistrohu' })
      navigate('/kodi')
    },
  })
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    register.mutate(new FormData(event.currentTarget))
  }

  return (
    <main className="phone">
      <StepHeader text={t.step(1)} back="/" />
      <form className="pad grow form" onSubmit={submit}>
        <h1 className="display">{t.registerTitle}</h1>
        <p className="muted lead">{t.registerText}</p>
        <label className="field">{t.name}<input name="name" autoComplete="given-name" maxLength={60} required pattern=".*\S.*" /></label>
        <label className="field">{t.email}<input name="email" type="email" autoComplete="email" maxLength={254} required aria-describedby="email-hint" /></label>
        <p id="email-hint" className="hint">{t.emailHint}</p>
        <label className="check"><input type="checkbox" name="age" required /><span>{t.age}</span></label>
        <label className="check">
          <input type="checkbox" name="terms" required />
          <span>{t.acceptBefore}<Link to="/kushtet" target="_blank"><strong>{t.acceptLink}</strong></Link>.</span>
        </label>
        <label className="check">
          <input type="checkbox" name="marketing" />
          <span>{t.marketing} <span className="muted">{t.marketingHint}</span></span>
        </label>
        <div className="bottom">
          <ErrorText error={register.error} />
          <button className="button primary" disabled={register.isPending}>{t.sendCode}</button>
          <p className="small muted">{t.registerPrivacy} <Link to="/privatesia" target="_blank">{t.privacyNotice}</Link></p>
        </div>
      </form>
    </main>
  )
}
