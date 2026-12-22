import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '../api/client'
import type { AccessEntry, DeletionRequest } from '../api/types'
import { Dialog } from '../components/Dialog'
import { dayTime, fullDate } from '../lib/format'
import { staffError } from '../staff/staffError'

export function DeletionRequests({ onOpen, showEmpty = false }: { onOpen: (id: string) => void; showEmpty?: boolean }) {
  const queryClient = useQueryClient()
  const [confirming, setConfirming] = useState<DeletionRequest | null>(null)
  const requests = useQuery({ queryKey: ['owner', 'deletions'], queryFn: () => api.get<DeletionRequest[]>('/owner/deletion-requests') })
  const erase = useMutation({
    mutationFn: (id: string) => api.post(`/owner/deletion-requests/${id}/complete`),
    onSuccess: () => {
      setConfirming(null)
      return queryClient.invalidateQueries({ queryKey: ['owner'] })
    },
  })

  return (
    <>
      {showEmpty && requests.data?.length === 0 && <section className="panel side-panel"><h2>Kërkesat për fshirje</h2><p className="muted">Asnjë kërkesë e hapur.</p></section>}
      {requests.data?.map(r => (
        <section key={r.customerId} className="panel side-panel urgent">
          <h2>Kërkesë për fshirje</h2>
          <p>{r.name} kërkoi fshirjen e llogarisë më {fullDate(r.requestedAt)}. Afati: <strong>{fullDate(r.deadline)}</strong>.</p>
          <p className="small muted">Emri dhe emaili fshihen. Vizitat mbeten në raporte pa emër.</p>
          <div className="button-row">
            <button className="button danger compact" onClick={() => setConfirming(r)}>Fshi të dhënat</button>
            <button className="button light compact" onClick={() => onOpen(r.customerId)}>Shiko llogarinë</button>
          </div>
        </section>
      ))}
      {confirming && (
        <Dialog title={`Fshi të dhënat: ${confirming.name}`} onClose={() => setConfirming(null)}>
          <p className="muted">Emri dhe emaili fshihen përgjithmonë. Kjo nuk kthehet mbrapsht.</p>
          {erase.error && <p className="error-text" role="alert">{staffError(erase.error)}</p>}
          <button className="button danger" disabled={erase.isPending} onClick={() => erase.mutate(confirming.customerId)}>Po, fshi të dhënat</button>
          <button className="link center" onClick={() => setConfirming(null)}>Anulo</button>
        </Dialog>
      )}
    </>
  )
}

export function AccessLogPanel({ limit }: { limit: number }) {
  const log = useQuery({ queryKey: ['owner', 'access-log', limit], queryFn: () => api.get<AccessEntry[]>(`/owner/access-log?limit=${limit}`) })
  return (
    <section className="panel side-panel">
      <h2>Regjistri i aksesit</h2>
      <p className="small muted">Kush pa, eksportoi ose fshiu të dhëna klientësh.</p>
      <ul className="access-log">
        {log.data?.map(e => <li key={e.id}><span><strong>{e.actor}</strong> {describe(e)}</span><small className="muted">{dayTime(e.createdAt)}</small></li>)}
        {log.data?.length === 0 && <li className="muted">Ende asnjë veprim.</li>}
      </ul>
    </section>
  )
}

function describe(entry: AccessEntry): string {
  switch (entry.action) {
    case 'VIEWED_CUSTOMER': return `hapi llogarinë: ${entry.customerName ?? 'klient i fshirë'}`
    case 'EXPORTED_CUSTOMERS': return `eksportoi listën e klientëve (${entry.amount})`
    case 'ERASED_CUSTOMER': return 'fshiu një llogari me kërkesë të klientit'
    case 'ERASED_INACTIVE': return `fshiu ${entry.amount} llogari joaktive prej 24 muajsh`
    case 'ERASED_OVERDUE': return `fshiu ${entry.amount} llogari me kërkesë, para afatit 30-ditor`
  }
}
