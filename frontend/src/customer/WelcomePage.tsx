import { useQuery } from '@tanstack/react-query'
import { MapPin } from 'lucide-react'
import { Link, Navigate } from 'react-router'
import { api } from '../api/client'
import type { Card } from '../api/types'
import { business } from '../business'
import { Logo } from '../components/Brand'
import { LanguageTabs } from '../components/LanguageSwitch'
import { StampGrid } from '../components/StampGrid'
import { useI18n } from '../i18n/context'

export function WelcomePage() {
  const { t } = useI18n()
  const card = useQuery({ queryKey: ['card'], queryFn: () => api.get<Card>('/customer/card') })
  if (card.data) return <Navigate to="/karta" replace />

  return (
    <main className="phone welcome">
      <header className="top-row">
        <span className="address"><MapPin size={17} aria-hidden />{business.address}</span>
        <LanguageTabs />
      </header>
      <section className="hero">
        <Logo size={45} />
        <div className="ticket">
          <div className="ticket-head"><strong>{t.cardTitle}</strong><b>3/9</b></div>
          <StampGrid stamps={3} />
        </div>
      </section>
      <div className="pad grow">
        <h1 className="display">{t.welcomeTitle[0]}<br />{t.welcomeTitle[1]}</h1>
        <p className="muted lead">{t.welcomeText}</p>
        <Link className="button primary" to="/regjistrohu">{t.createCard}</Link>
        <Link className="link center" to="/hyr">{t.haveCard}</Link>
      </div>
      <footer className="pad small muted">
        {t.onlyNameEmail} <Link to="/privatesia">{t.howWeUseData}</Link><br />
        {business.name}, {t.phone} <a href={business.phoneHref}>{business.phone}</a>
      </footer>
    </main>
  )
}
