import { ChevronRight, WalletCards } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { api } from '../api/client'
import type { Card } from '../api/types'
import { Logo, StampMark, Starburst } from '../components/Brand'
import { LanguageMenu } from '../components/LanguageSwitch'
import { QrCode } from '../components/QrCode'
import { StampGrid } from '../components/StampGrid'
import { useI18n } from '../i18n/context'
import { dayTime } from '../lib/format'
import { useCard } from './CustomerLayout'
import { SaveCardDialog } from './SaveCardDialog'

export function CardPage() {
  const card = useCard()
  return card.rewardReady ? <RewardCard card={card} /> : <CollectingCard card={card} />
}

function CardLanguage() {
  return <LanguageMenu onChange={language => void api.patch('/customer/profile', { language }).catch(() => {})} />
}

function CollectingCard({ card }: { card: Card }) {
  const { t } = useI18n()
  const [saving, setSaving] = useState(false)
  return (
    <>
      <header className="card-header">
        <div><Logo size={17} /><h1>{t.hello(card.name)}</h1></div>
        <CardLanguage />
      </header>
      <section className="loyalty-card">
        <div className="loyalty-head">
          <div><strong>{t.cardTitle}</strong><p>{t.remaining(card.stampsRequired - card.stamps)}</p></div>
          <span className="count" aria-hidden><b>{card.stamps}</b>/{card.stampsRequired}</span>
        </div>
        <StampGrid stamps={card.stamps} total={card.stampsRequired} />
      </section>
      <section className="panel qr-panel">
        <QrCode value={card.qrPayload} label={t.qrAlt} />
        <div>
          <h2>{t.showCode}</h2>
          <p className="muted">{t.showCodeText}</p>
          <p className="muted">{t.code}: <strong className="ink">{card.cardCode}</strong></p>
        </div>
      </section>
      <button className="button dark inset" onClick={() => setSaving(true)}>
        <WalletCards size={20} aria-hidden />{t.saveToPhone}
      </button>
      <Link className="panel last-visit" to="/karta/historiku">
        <StampMark />
        <span>
          <small className="muted">{t.lastStamp}</small>
          <strong>{card.lastVisit ? `${card.lastVisit.productName} · ${dayTime(card.lastVisit.createdAt, t)}` : t.noVisits}</strong>
        </span>
        <ChevronRight size={20} aria-hidden />
      </Link>
      {saving && <SaveCardDialog card={card} onClose={() => setSaving(false)} />}
    </>
  )
}

function RewardCard({ card }: { card: Card }) {
  const { t } = useI18n()
  const [congrats, free] = t.rewardTitle(card.name)
  return (
    <>
      <header className="card-header reward-header"><Logo size={17} /><CardLanguage /></header>
      <div className="pad">
        <h1 className="display">{congrats}<br />{free}</h1>
        <p className="lead">{t.rewardText}</p>
      </div>
      <section className="panel reward-stamps">
        <div aria-hidden>{Array.from({ length: card.stampsRequired }, (_, i) => <StampMark key={i} index={i} />)}</div>
        <Starburst><small>{t.stamp(card.stampsRequired + 1)}</small><b>{t.free}</b></Starburst>
      </section>
      <section className="panel qr-panel">
        <QrCode value={card.qrPayload} label={t.qrAlt} />
        <div>
          <h2>{t.rewardScan}</h2>
          <p className="muted">{t.code}: <strong className="ink">{card.cardCode}</strong></p>
        </div>
      </section>
    </>
  )
}
