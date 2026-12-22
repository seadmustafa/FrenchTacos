import { useQuery } from '@tanstack/react-query'
import { Check } from 'lucide-react'
import { api } from '../api/client'
import type { History } from '../api/types'
import { StampMark } from '../components/Brand'
import { LoadFailed, Loading } from '../components/Feedback'
import { useI18n } from '../i18n/context'
import { dayTime, fullDate, groupBy, month } from '../lib/format'

export function HistoryPage() {
  const { t } = useI18n()
  const history = useQuery({ queryKey: ['history'], queryFn: () => api.get<History>('/customer/visits') })
  if (history.isPending) return <Loading />
  if (!history.data) return <LoadFailed error={history.error} retry={() => history.refetch()} />
  const { visits, stamps, memberSince } = history.data
  const free = visits.filter(v => v.kind === 'REWARD').length

  return (
    <>
      <header className="page-title">
        <h1 className="display">{t.historyTitle}</h1>
        <p className="muted">{visits.length ? t.historySummary(visits.length, fullDate(memberSince, t), free, stamps) : t.historyEmpty}</p>
      </header>
      {groupBy(visits, v => month(v.createdAt, t)).map(([name, items]) => (
        <section key={name}>
          <h2 className="group-title">{name}</h2>
          <ul className="panel list">
            {items.map((visit, i) => (
              <li key={visit.createdAt}>
                {visit.kind === 'REWARD'
                  ? <span className="stamp-mark used" aria-hidden><Check size={16} /></span>
                  : <StampMark index={i} />}
                <span><strong>{visit.productName}</strong><small className="muted">{dayTime(visit.createdAt, t)}</small></span>
                {visit.kind === 'REWARD' && <span className="pill">{t.free}</span>}
                {visit.kind === 'STAMP' && <b className="accent">{t.stamp(visit.stampNumber!)}</b>}
                {visit.kind === 'PAID' && <span className="muted small">{t.paidNoStamp}</span>}
              </li>
            ))}
          </ul>
        </section>
      ))}
      <p className="pad small muted">{t.historyKept}</p>
    </>
  )
}
