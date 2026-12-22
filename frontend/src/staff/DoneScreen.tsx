import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '../api/client'
import type { Receipt, StaffMe } from '../api/types'
import { ProgressBars } from '../components/ProgressBars'
import { countdown, time } from '../lib/format'
import { useSecondsUntil } from '../lib/hooks'
import { staffError } from './staffError'

const titles = { STAMP: 'Vula u shtua', REWARD: 'Porosia falas u dha', PAID: 'Porosia u regjistrua' }

export function DoneScreen({ me, receipt, onNext }: { me: StaffMe; receipt: Receipt; onNext: () => void }) {
  const [stamps, setStamps] = useState(receipt.stamps)
  const undo = useMutation({
    mutationFn: () => api.post<Receipt>(`/staff/visits/${receipt.visitId}/undo`),
    onSuccess: undone => setStamps(undone.stamps),
  })
  const left = useSecondsUntil(receipt.undoUntil)
  const undone = undo.isSuccess

  return (
    <main className="staff-pad grow done">
      <header className="staff-top"><span className="muted">{me.name}, {me.registerName}</span><span className="muted">{time(receipt.createdAt)}</span></header>
      <div className="done-body" role="status">
        <div className={`big-stamp ${undone ? 'undone' : ''}`} aria-hidden>
          <span><b>FT</b><small>{receipt.kind === 'STAMP' ? `vula ${receipt.stamps}` : receipt.kind === 'REWARD' ? 'falas' : 'plot'}</small></span>
        </div>
        <h1 className="display">{undone ? 'U anulua' : titles[receipt.kind]}</h1>
        <p className="muted">
          {receipt.customerName} tani ka {stamps} nga 9 vula.<br />
          {!undone && `${receipt.productName}, regjistruar nga ${me.name}.`}
        </p>
        <ProgressBars stamps={stamps} />
        {undo.error && <p className="error-text" role="alert">{staffError(undo.error)}</p>}
      </div>
      <div className="bottom">
        <button className="button primary" onClick={onNext}>Skano klientin tjetër</button>
        {!undone && left > 0 && (
          <button className="link center" disabled={undo.isPending} onClick={() => undo.mutate()}>
            Gabim? Anuloje brenda {countdown(left)}
          </button>
        )}
      </div>
    </main>
  )
}
