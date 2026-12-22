import { useMutation, useQuery } from '@tanstack/react-query'
import { Check, ChevronLeft } from 'lucide-react'
import { useState } from 'react'
import { api } from '../api/client'
import type { CustomerCard, Receipt } from '../api/types'
import { Starburst } from '../components/Brand'
import { Loading } from '../components/Feedback'
import { ProgressBars } from '../components/ProgressBars'
import { dayTime } from '../lib/format'
import { staffError } from './staffError'

interface Props {
  card: CustomerCard
  onCancel: () => void
  onDone: (receipt: Receipt) => void
}

export function OrderScreen({ card, onCancel, onDone }: Props) {
  const products = useQuery({ queryKey: ['staff-products'], queryFn: () => api.get<{ id: string; name: string }[]>('/staff/products') })
  const [productId, setProductId] = useState<string | null>(null)
  const [redeeming, setRedeeming] = useState(card.rewardReady)
  // Një identifikues për porosi: riprovimi pas një gabimi rrjeti nuk shton dy vula.
  const [requestId, setRequestId] = useState(() => crypto.randomUUID())
  const product = products.data?.find(p => p.id === productId)

  const save = useMutation({
    mutationFn: () => api.post<Receipt>(`/staff/cards/${card.customerId}/${redeeming ? 'rewards' : 'stamps'}`, { productId, requestId }),
    onSuccess: onDone,
  })
  const choose = (id: string) => {
    setProductId(id)
    setRequestId(crypto.randomUUID())
    save.reset()
  }

  return (
    <main className="staff-pad grow">
      <header className="staff-back">
        <button className="round" aria-label="Kthehu" onClick={onCancel}><ChevronLeft size={22} aria-hidden /></button>
        <span className="muted">Karta u gjet</span>
      </header>
      {redeeming ? (
        <section className="reward-banner">
          <strong>{card.name}, kodi {card.cardCode}</strong>
          <h1 className="display">Ka një porosi falas</h1>
          <p>9 nga 9 vula. Pyete nëse do ta përdorë sot.</p>
          <Starburst><b>Falas</b></Starburst>
        </section>
      ) : (
        <section className="customer-banner">
          <span className="avatar large">{card.name.charAt(0)}</span>
          <div><strong>{card.name}</strong><span className="muted">Vula {card.stamps} nga 9, kodi {card.cardCode}</span></div>
          <ProgressBars stamps={card.stamps} next />
        </section>
      )}
      <h2 className="display">{redeeming ? 'Çfarë merr falas?' : 'Çfarë porositi?'}</h2>
      {products.isPending && <Loading />}
      {products.error && <p className="error-text" role="alert">{staffError(products.error)}</p>}
      <div className="products" role="group" aria-label="Produkti">
        {products.data?.map(p => (
          <button key={p.id} aria-pressed={p.id === productId} onClick={() => choose(p.id)}>
            {p.name}{p.id === productId && <Check size={20} aria-hidden />}
          </button>
        ))}
      </div>
      {!redeeming && card.recentVisits.length > 0 && (
        <section className="recent">
          <h3>Vizitat e fundit</h3>
          {card.recentVisits.map(v => <p key={v.createdAt}><span>{v.productName}</span><span className="muted">{dayTime(v.createdAt)}</span></p>)}
        </section>
      )}
      <div className="bottom">
        {save.error
          ? <p className="error-text" role="alert">{staffError(save.error)}</p>
          : !redeeming && <p className="muted order-hint">{hint(card, product?.name)}</p>}
        <button className="button primary" disabled={!product || save.isPending} onClick={() => save.mutate()}>
          {redeeming ? (product ? `Jep falas: ${product.name}` : 'Jep falas') : card.rewardReady ? 'Regjistro porosinë' : 'Shto vulën'}
        </button>
        {redeeming
          ? <button className="button ghost" onClick={() => {
              setRedeeming(false)
              setRequestId(crypto.randomUUID())
              save.reset()
            }}>Jo sot, porosi me pagesë</button>
          : <button className="link center" onClick={onCancel}>Anulo</button>}
      </div>
    </main>
  )
}

function hint(card: CustomerCard, productName?: string): string {
  if (!productName) return 'Zgjidh produktin që porositi klienti.'
  if (card.rewardReady) return `${productName}. Karta mbetet plot, dhurata pret herën tjetër.`
  return `${productName}. Kjo bëhet vula ${card.stamps + 1} nga 9.`
}
