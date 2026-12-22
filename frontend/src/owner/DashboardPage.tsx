import { keepPreviousData, useMutation, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { api } from '../api/client'
import type { Dashboard, DeletionRequest, RecentVisit } from '../api/types'
import { LoadFailed, Loading } from '../components/Feedback'
import { sq } from '../i18n/sq'
import { day, dayTime, fullDate, number, shortDay, time } from '../lib/format'
import { niceMax } from './chart'

export function DashboardPage() {
  const [days, setDays] = useState(30)
  const dashboard = useQuery({
    queryKey: ['owner', 'dashboard', days],
    queryFn: () => api.get<Dashboard>(`/owner/dashboard?days=${days}`),
    placeholderData: keepPreviousData,
  })
  const recent = useQuery({ queryKey: ['owner', 'recent'], queryFn: () => api.get<RecentVisit[]>('/owner/visits/recent'), refetchInterval: 15_000 })
  const requests = useQuery({ queryKey: ['owner', 'deletions'], queryFn: () => api.get<DeletionRequest[]>('/owner/deletion-requests') })
  const report = useMutation({ mutationFn: () => api.download(`/owner/report.csv?days=${days}`) })

  if (dashboard.isPending) return <Loading />
  if (!dashboard.data) return <LoadFailed error={dashboard.error} retry={() => dashboard.refetch()} />
  const { totals, previousVisits, daily, topProducts, from, to } = dashboard.data
  const change = previousVisits ? Math.round(((totals.visits - previousVisits) / previousVisits) * 100) : null

  return (
    <>
      <header className="owner-header">
        <h1 className="display">Përmbledhje</h1>
        <div className="segmented" role="group" aria-label="Periudha">
          {[7, 30, 90].map(d => <button key={d} aria-pressed={d === days} onClick={() => setDays(d)}>{d} ditë</button>)}
        </div>
        <button className="button small-outline" disabled={report.isPending} onClick={() => report.mutate()}>Shkarko raportin</button>
      </header>
      {requests.data && requests.data.length > 0 && (
        <div className="alert-bar">
          <strong>{requests.data.length === 1 ? '1 kërkesë' : `${requests.data.length} kërkesa`} për fshirje të dhënash</strong>
          <span className="muted">Duhet përfunduar deri më {fullDate(requests.data[0].deadline)}.</span>
          <Link to="/paneli/klientet"><strong>Hap kërkesën</strong></Link>
        </div>
      )}
      <section className="panel kpis" aria-label="Treguesit">
        <Kpi label="Vizita" value={number(totals.visits)}
          note={change === null ? `në ${days} ditë` : `${change >= 0 ? '+' : ''}${change}% nga ${days} ditët e mëparshme`}
          tone={change === null ? '' : change >= 0 ? 'good' : 'bad'} />
        <Kpi label="Klientë që u kthyen" value={percent(totals.returningCustomers, totals.customers, 0)} note="me 2 ose më shumë vizita" />
        <Kpi label="Porosi falas" value={number(totals.rewards)} note={`${percent(totals.rewards, totals.visits, 1)} e vizitave`} />
        <Kpi label="Klientë të rinj" value={number(totals.newCustomers)} note="u regjistruan me QR" />
      </section>
      <div className="owner-grid">
        <section className="panel chart-panel">
          <header><h2>Vizita në ditë</h2><small className="muted">{shortDay(from)} deri {shortDay(to)}</small></header>
          <VisitsChart daily={daily} />
        </section>
        <section className="panel top-products">
          <h2>Më të porositurat</h2>
          {topProducts.length === 0 && <p className="muted">Ende asnjë porosi në këtë periudhë.</p>}
          {topProducts.map(p => (
            <div key={p.name}>
              <span><strong>{p.name}</strong><span>{number(p.visits)}</span></span>
              <span className="bar"><i style={{ width: `${(p.visits / topProducts[0].visits) * 100}%` }} /></span>
            </div>
          ))}
        </section>
      </div>
      <section className="panel table-panel">
        <h2>Vizitat e fundit</h2>
        <div className="table-scroll">
          <table>
            <thead><tr><th>Ora</th><th>Klienti</th><th>Produkti</th><th>Lloji</th><th>Stafi</th></tr></thead>
            <tbody>
              {recent.data?.map(v => (
                <tr key={v.id}>
                  <td>{day(v.createdAt) === sq.today ? time(v.createdAt) : dayTime(v.createdAt)}</td>
                  <td><strong>{v.customerName ?? 'I fshirë'}</strong></td>
                  <td>{v.productName}</td>
                  <td><VisitType visit={v} /></td>
                  <td>{v.staffName}</td>
                </tr>
              ))}
              {recent.data?.length === 0 && <tr><td colSpan={5} className="muted">Ende asnjë vizitë.</td></tr>}
            </tbody>
          </table>
        </div>
      </section>
    </>
  )
}

function percent(part: number, whole: number, digits: number) {
  return `${number(whole ? (part / whole) * 100 : 0, digits)}%`
}

function VisitType({ visit }: { visit: RecentVisit }) {
  if (visit.kind === 'REWARD') return <span className="pill">Falas</span>
  if (visit.kind === 'PAID') return <>Karta plot</>
  return visit.stampNumber === 9 ? <b className="accent">Vulë 9 nga 9</b> : <>Vulë {visit.stampNumber} nga 9</>
}

function Kpi({ label, value, note, tone = '' }: { label: string; value: string; note: string; tone?: string }) {
  return <div><span>{label}</span><b>{value}</b><small className={tone || 'muted'}>{note}</small></div>
}

function VisitsChart({ daily }: { daily: Dashboard['daily'] }) {
  const max = niceMax(Math.max(...daily.map(d => d.visits)))
  const labelEvery = Math.ceil(daily.length / 5)
  return (
    <div className="visits-chart">
      <div className="y-axis" aria-hidden>{[3, 2, 1, 0].map(i => <span key={i}>{(max / 3) * i}</span>)}</div>
      <ol>
        {daily.map((d, i) => (
          <li key={d.day} className={i === daily.length - 1 ? 'today' : ''} aria-label={`${shortDay(d.day)}: ${d.visits} vizita`}>
            <i style={{ height: `${(d.visits / max) * 100}%` }} />
            <span className="tip" aria-hidden>{shortDay(d.day)}: <b>{d.visits}</b></span>
            {(daily.length - 1 - i) % labelEvery === 0 && <small aria-hidden>{shortDay(d.day)}</small>}
          </li>
        ))}
      </ol>
    </div>
  )
}
