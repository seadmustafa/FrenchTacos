import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '../api/client'
import type { Product } from '../api/types'
import { Dialog } from '../components/Dialog'
import { LoadFailed, Loading } from '../components/Feedback'
import { staffError } from '../staff/staffError'

type Draft = Omit<Product, 'id'> & { id?: string }

export function ProductsPage() {
  const queryClient = useQueryClient()
  const [draft, setDraft] = useState<Draft | null>(null)
  const products = useQuery({ queryKey: ['owner', 'products'], queryFn: () => api.get<Product[]>('/owner/products') })
  const save = useMutation({
    mutationFn: ({ id, ...body }: Draft) => id ? api.put(`/owner/products/${id}`, body) : api.post('/owner/products', body),
    onSuccess: () => {
      setDraft(null)
      return queryClient.invalidateQueries({ queryKey: ['owner', 'products'] })
    },
  })
  const open = (next: Draft) => {
    save.reset()
    setDraft(next)
  }

  if (products.isPending) return <Loading />
  if (!products.data) return <LoadFailed error={products.error} retry={() => products.refetch()} />
  return (
    <>
      <header className="owner-header">
        <div><h1 className="display">Produktet</h1><p className="muted">Këto shfaqen në arkë kur stafi shton një vulë.</p></div>
        <button className="button dark compact" onClick={() => open({ name: '', active: true, sortOrder: 100 })}>Shto produkt</button>
      </header>
      <section className="panel table-panel">
        <div className="table-scroll"><table>
          <thead><tr><th>Produkti</th><th>Renditja</th><th>Gjendja</th><th><span className="sr-only">Veprime</span></th></tr></thead>
          <tbody>{products.data.map(p => (
            <tr key={p.id} className={p.active ? '' : 'inactive'}>
              <td><strong>{p.name}</strong></td><td>{p.sortOrder}</td><td>{p.active ? 'Aktiv' : 'Joaktiv'}</td>
              <td><button className="link" aria-label={`Ndrysho ${p.name}`} onClick={() => open(p)}><strong>Ndrysho</strong></button></td>
            </tr>
          ))}</tbody>
        </table></div>
      </section>
      {draft && (
        <Dialog title={draft.id ? 'Ndrysho produktin' : 'Produkt i ri'} onClose={() => setDraft(null)}>
          <form className="form" onSubmit={event => {
            event.preventDefault()
            save.mutate(draft)
          }}>
            <label className="field">Emri<input value={draft.name} maxLength={60} required pattern=".*\S.*" onChange={e => setDraft({ ...draft, name: e.target.value })} /></label>
            <label className="field">Renditja<input type="number" value={draft.sortOrder} min={0} max={9999} required onChange={e => setDraft({ ...draft, sortOrder: e.target.valueAsNumber || 0 })} /></label>
            <label className="check"><input type="checkbox" checked={draft.active} onChange={e => setDraft({ ...draft, active: e.target.checked })} /><span>Shfaqe në arkë</span></label>
            {save.error && <p className="error-text" role="alert">{staffError(save.error)}</p>}
            <button className="button primary" disabled={save.isPending}>Ruaj</button>
            <button type="button" className="link center" onClick={() => setDraft(null)}>Anulo</button>
          </form>
        </Dialog>
      )}
    </>
  )
}
