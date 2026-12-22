import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Download } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { api } from '../api/client'
import type { Language, Profile } from '../api/types'
import { business } from '../business'
import { Dialog } from '../components/Dialog'
import { ErrorText, LoadFailed, Loading } from '../components/Feedback'
import { languageCodes, languages, useI18n } from '../i18n/context'
import { fullDate } from '../lib/format'

export function MyDataPage() {
  const { t, setLanguage } = useI18n()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [dialog, setDialog] = useState<'name' | 'delete' | null>(null)
  const profile = useQuery({ queryKey: ['profile'], queryFn: () => api.get<Profile>('/customer/profile') })

  const update = useMutation({
    mutationFn: (change: { name?: string; language?: Language; marketingOptIn?: boolean }) =>
      api.patch<Profile>('/customer/profile', change),
    onSuccess: data => {
      queryClient.setQueryData(['profile'], data)
      void queryClient.invalidateQueries({ queryKey: ['card'] })
      setDialog(null)
    },
  })
  const leave = async () => {
    await navigate('/', { replace: true })
    queryClient.clear()
  }
  const remove = useMutation({ mutationFn: () => api.delete('/customer/account'), onSuccess: leave })
  const signOut = useMutation({ mutationFn: () => api.post('/auth/logout'), onSuccess: leave })
  const download = useMutation({ mutationFn: () => api.download('/customer/export') })

  if (profile.isPending) return <Loading />
  if (!profile.data) return <LoadFailed error={profile.error} retry={() => profile.refetch()} />
  const me = profile.data

  return (
    <>
      <header className="page-title">
        <h1 className="display">{t.dataTitle}</h1>
        <p className="muted">{t.dataText}</p>
      </header>
      <dl className="panel rows">
        <div><dt>{t.name}</dt><dd>{me.name}</dd><button className="link accent" onClick={() => setDialog('name')}>{t.edit}</button></div>
        <div><dt>{t.email}</dt><dd>{me.email}</dd><small className="muted">{t.confirmed}</small></div>
        <div><dt>{t.visits}</dt><dd>{t.visitCount(me.visitCount)}</dd><small className="muted">{t.kept24}</small></div>
        <div><dt>{t.memberSince}</dt><dd>{fullDate(me.memberSince, t)}</dd></div>
      </dl>
      <div className="panel rows">
        <label className="switch-row">
          <span><strong>{t.offers}</strong><small className="muted">{t.offersText}</small></span>
          <input type="checkbox" role="switch" checked={me.marketingOptIn} disabled={update.isPending}
            onChange={event => update.mutate({ marketingOptIn: event.target.checked })} />
        </label>
        <div className="language-row">
          <span><small className="muted">{t.language}</small><strong>{t.languageName}</strong></span>
          <span>
            {languageCodes.filter(code => languages[code] !== t).map(code => (
              <button key={code} className="link accent" onClick={() => {
                setLanguage(code)
                update.mutate({ language: code })
              }}>{languages[code].languageName}</button>
            ))}
          </span>
        </div>
      </div>
      <ErrorText error={update.error ?? download.error ?? signOut.error} />
      <button className="button dark inset" disabled={download.isPending} onClick={() => download.mutate()}>
        <Download size={19} aria-hidden />{t.downloadData}
      </button>
      <button className="button outline inset" onClick={() => setDialog('delete')}>{t.deleteAccount}</button>
      <div className="pad small muted data-footer">
        <p>{t.deleteText}</p>
        <p className="links">
          <Link to="/privatesia">{t.privacyNotice}</Link>
          <Link to="/kushtet">{t.terms}</Link>
          <a href={business.regulator} target="_blank" rel="noreferrer">{t.complaint}</a>
        </p>
        <p>{t.dataKeeper(business.address)} <a href={`mailto:${business.email}`}>{business.email}</a></p>
        <button className="link" onClick={() => signOut.mutate()}>{t.signOut}</button>
      </div>

      {dialog === 'name' && (
        <Dialog title={t.name} onClose={() => setDialog(null)}>
          <form className="form" onSubmit={event => {
            event.preventDefault()
            update.mutate({ name: String(new FormData(event.currentTarget).get('name')) })
          }}>
            <label className="field">{t.name}<input name="name" defaultValue={me.name} maxLength={60} required pattern=".*\S.*" /></label>
            <button className="button primary" disabled={update.isPending}>{t.save}</button>
            <button type="button" className="link center" onClick={() => setDialog(null)}>{t.cancel}</button>
          </form>
        </Dialog>
      )}
      {dialog === 'delete' && (
        <Dialog title={t.deleteConfirmTitle} onClose={() => setDialog(null)}>
          <p className="muted">{t.deleteConfirmText}</p>
          <ErrorText error={remove.error} />
          <button className="button danger" disabled={remove.isPending} onClick={() => remove.mutate()}>{t.deleteConfirm}</button>
          <button className="link center" onClick={() => setDialog(null)}>{t.cancel}</button>
        </Dialog>
      )}
    </>
  )
}
