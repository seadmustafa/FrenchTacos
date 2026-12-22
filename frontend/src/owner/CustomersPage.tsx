import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Search } from 'lucide-react'
import { useState } from 'react'
import { api } from '../api/client'
import type { CustomerDetail, CustomerPage } from '../api/types'
import { Dialog } from '../components/Dialog'
import { LoadFailed, Loading } from '../components/Feedback'
import { day, dayTime, fullDate, number } from '../lib/format'
import { useDebounced } from '../lib/hooks'
import { AccessLogPanel, DeletionRequests } from './PrivacyPanels'

export function CustomersPage() {
  const queryClient = useQueryClient()
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)
  const [openId, setOpenId] = useState<string | null>(null)
  const query = useDebounced(search)
  const customers = useQuery({
    queryKey: ['owner', 'customers', query, page],
    queryFn: () => api.get<CustomerPage>(`/owner/customers?q=${encodeURIComponent(query)}&page=${page}`),
    placeholderData: keepPreviousData,
  })
  const refreshLog = () => void queryClient.invalidateQueries({ queryKey: ['owner', 'access-log'] })
  const exportCsv = useMutation({ mutationFn: () => api.download('/owner/customers.csv'), onSuccess: refreshLog })

  if (customers.isPending) return <Loading />
  if (!customers.data) return <LoadFailed error={customers.error} retry={() => customers.refetch()} />
  const { items, matching, total, rewardsReady, pageSize } = customers.data
  const pages = Math.max(1, Math.ceil(matching / pageSize))

  return (
    <>
      <header className="owner-header">
        <div><h1 className="display">Klientët</h1><p className="muted">{number(total)} klientë në kartë. {rewardsReady} kanë një porosi falas gati.</p></div>
        <label className="search"><Search size={16} aria-hidden />
          <input type="search" placeholder="Kërko me emër ose email" aria-label="Kërko me emër ose email" value={search}
            onChange={event => {
              setSearch(event.target.value)
              setPage(0)
            }} />
        </label>
        <button className="button small-outline" disabled={exportCsv.isPending} onClick={() => exportCsv.mutate()}>Eksporto CSV</button>
      </header>
      <div className="owner-grid customers">
        <section className="panel table-panel">
          <div className="table-scroll">
            <table>
              <thead><tr><th>Klienti</th><th>Vula</th><th>Vizita</th><th>E fundit</th><th>Gjuha</th><th>Oferta</th><th><span className="sr-only">Veprime</span></th></tr></thead>
              <tbody>
                {items.map(c => (
                  <tr key={c.id}>
                    <td><strong>{c.name}</strong><small className="muted">{c.email}</small></td>
                    <td>{c.stamps === 9
                      ? <span className="pill">Falas gati</span>
                      : <span className="mini-stamps">{c.stamps} nga 9<span className="bar"><i style={{ width: `${(c.stamps / 9) * 100}%` }} /></span></span>}</td>
                    <td>{c.visits}</td>
                    <td>{c.lastVisitAt ? day(c.lastVisitAt) : 'Asnjë'}</td>
                    <td>{c.language}</td>
                    <td>{c.marketingOptIn ? 'Po' : 'Jo'}</td>
                    <td><button className="link" aria-label={`Hap llogarinë: ${c.name}`} onClick={() => setOpenId(c.id)}><strong>Hap</strong></button></td>
                  </tr>
                ))}
                {items.length === 0 && <tr><td colSpan={7} className="muted">Nuk u gjet asnjë klient.</td></tr>}
              </tbody>
            </table>
          </div>
          <footer>
            <small className="muted">Emailet shfaqen të fshehura. Hapja e plotë e një klienti shënohet në regjistrin e aksesit.</small>
            {pages > 1 && (
              <span className="pager">
                <button className="link" disabled={page === 0} onClick={() => setPage(page - 1)}>Para</button>
                {page + 1} nga {pages}
                <button className="link" disabled={page + 1 >= pages} onClick={() => setPage(page + 1)}>Pas</button>
              </span>
            )}
          </footer>
        </section>
        <div className="side-stack">
          <DeletionRequests onOpen={setOpenId} />
          <AccessLogPanel limit={5} />
        </div>
      </div>
      {openId && <CustomerDialog id={openId} onClose={() => {
        setOpenId(null)
        refreshLog()
      }} />}
    </>
  )
}

export function CustomerDialog({ id, onClose }: { id: string; onClose: () => void }) {
  // Çdo hapje shënohet në regjistër, ndaj kjo pyetje nuk përsëritet vetë dhe nuk ruhet në cache.
  const customer = useQuery({
    queryKey: ['owner', 'customer', id],
    queryFn: () => api.get<CustomerDetail>(`/owner/customers/${id}`),
    staleTime: Infinity,
    gcTime: 0,
    refetchOnWindowFocus: false,
    refetchOnReconnect: false,
  })
  const c = customer.data
  return (
    <Dialog title={c?.name ?? 'Klienti'} onClose={onClose}>
      {customer.isPending && <Loading />}
      {customer.error && <LoadFailed error={customer.error} retry={() => customer.refetch()} />}
      {c && (
        <>
          <dl className="detail">
            <dt>Email</dt><dd>{c.email}</dd>
            <dt>Kodi</dt><dd>{c.cardCode}</dd>
            <dt>Vula</dt><dd>{c.stamps} nga 9</dd>
            <dt>Në kartë që nga</dt><dd>{fullDate(c.createdAt)}</dd>
            <dt>Gjuha</dt><dd>{c.language}</dd>
            <dt>Oferta me email</dt><dd>{c.marketingOptIn ? 'Po' : 'Jo'}</dd>
            {c.deletionRequestedAt && <><dt>Kërkoi fshirjen</dt><dd>{fullDate(c.deletionRequestedAt)}</dd></>}
          </dl>
          <h3>Vizitat</h3>
          <ul className="visit-lines">
            {c.visits.map(v => <li key={v.createdAt}><span>{v.productName}</span><span className="muted">{dayTime(v.createdAt)}</span></li>)}
            {c.visits.length === 0 && <li className="muted">Ende asnjë vizitë.</li>}
          </ul>
        </>
      )}
      <button className="link center" onClick={onClose}>Mbyll</button>
    </Dialog>
  )
}
