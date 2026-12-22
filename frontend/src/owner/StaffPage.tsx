import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '../api/client'
import type { PairingCode, Register, StaffRow } from '../api/types'
import { Dialog } from '../components/Dialog'
import { LoadFailed, Loading } from '../components/Feedback'
import { dayTime, time } from '../lib/format'
import { staffError } from '../staff/staffError'

interface StaffDraft { id?: string; name: string; active: boolean; pin: string }

export function StaffPage() {
  const queryClient = useQueryClient()
  const refresh = () => queryClient.invalidateQueries({ queryKey: ['owner'] })
  const [draft, setDraft] = useState<StaffDraft | null>(null)
  const [addingRegister, setAddingRegister] = useState(false)
  const [removing, setRemoving] = useState<Register | null>(null)
  const [pairing, setPairing] = useState<PairingCode | null>(null)

  const staff = useQuery({ queryKey: ['owner', 'staff'], queryFn: () => api.get<StaffRow[]>('/owner/staff') })
  const registers = useQuery({ queryKey: ['owner', 'registers'], queryFn: () => api.get<Register[]>('/owner/registers') })

  const saveStaff = useMutation({
    mutationFn: ({ id, name, active, pin }: StaffDraft) => {
      const body = { name, active, pin: pin || null }
      return id ? api.put(`/owner/staff/${id}`, body) : api.post('/owner/staff', body)
    },
    onSuccess: () => {
      setDraft(null)
      return refresh()
    },
  })
  const pair = useMutation({
    mutationFn: (target: { id: string } | { name: string }) => 'id' in target
      ? api.post<PairingCode>(`/owner/registers/${target.id}/pairing`)
      : api.post<PairingCode>('/owner/registers', target),
    onSuccess: code => {
      setAddingRegister(false)
      setPairing(code)
      return refresh()
    },
  })
  const removeRegister = useMutation({
    mutationFn: (id: string) => api.delete(`/owner/registers/${id}`),
    onSuccess: () => {
      setRemoving(null)
      return refresh()
    },
  })

  if (staff.isPending || registers.isPending) return <Loading />
  if (!staff.data || !registers.data) return <LoadFailed error={staff.error ?? registers.error} retry={() => void refresh()} />

  const openDraft = (next: StaffDraft) => {
    saveStaff.reset()
    setDraft(next)
  }
  return (
    <>
      <header className="owner-header">
        <div><h1 className="display">Stafi</h1><p className="muted">Çdo punonjës hyn me emrin dhe PIN-in e tij, nga një telefon i lidhur me arkën.</p></div>
        <button className="button dark compact" onClick={() => openDraft({ name: '', active: true, pin: '' })}>Shto punonjës</button>
      </header>
      <div className="owner-grid halves">
        <section className="panel table-panel">
          <h2>Punonjësit</h2>
          <table><tbody>
            {staff.data.map(s => (
              <tr key={s.id} className={s.active ? '' : 'inactive'}>
                <td><strong>{s.name}</strong></td><td>{s.active ? 'Aktiv' : 'Joaktiv'}</td>
                <td><button className="link" aria-label={`Ndrysho ${s.name}`} onClick={() => openDraft({ ...s, pin: '' })}><strong>Ndrysho</strong></button></td>
              </tr>
            ))}
            {staff.data.length === 0 && <tr><td className="muted">Shto punonjësin e parë.</td></tr>}
          </tbody></table>
        </section>
        <section className="panel table-panel">
          <header className="panel-header"><h2>Arkat</h2><button className="link" onClick={() => {
            pair.reset()
            setAddingRegister(true)
          }}><strong>Shto arkë</strong></button></header>
          <table><tbody>
            {registers.data.map(r => (
              <tr key={r.id}>
                <td><strong>{r.name}</strong><small className="muted">{r.pairedAt ? `Lidhur: ${dayTime(r.pairedAt)}` : 'Pa telefon'}</small></td>
                <td><button className="link" onClick={() => pair.mutate({ id: r.id })}><strong>{r.pairedAt ? 'Lidh telefon tjetër' : 'Kod i ri'}</strong></button></td>
                <td><button className="link accent" aria-label={`Hiq ${r.name}`} onClick={() => setRemoving(r)}>Hiq</button></td>
              </tr>
            ))}
            {registers.data.length === 0 && <tr><td className="muted">Shto arkën e parë për të lidhur një telefon.</td></tr>}
          </tbody></table>
        </section>
      </div>

      {draft && (
        <Dialog title={draft.id ? 'Ndrysho punonjësin' : 'Punonjës i ri'} onClose={() => setDraft(null)}>
          <form className="form" onSubmit={event => {
            event.preventDefault()
            saveStaff.mutate(draft)
          }}>
            <label className="field">Emri<input value={draft.name} maxLength={60} required pattern=".*\S.*" onChange={e => setDraft({ ...draft, name: e.target.value })} /></label>
            <label className="field">{draft.id ? 'PIN i ri (lëre bosh për ta mbajtur)' : 'PIN me 4 shifra'}
              <input value={draft.pin} inputMode="numeric" autoComplete="off" pattern="\d{4}" maxLength={4} required={!draft.id} onChange={e => setDraft({ ...draft, pin: e.target.value })} />
            </label>
            <label className="check"><input type="checkbox" checked={draft.active} onChange={e => setDraft({ ...draft, active: e.target.checked })} /><span>Mund të hyjë në arkë</span></label>
            {saveStaff.error && <p className="error-text" role="alert">{staffError(saveStaff.error)}</p>}
            <button className="button primary" disabled={saveStaff.isPending}>Ruaj</button>
            <button type="button" className="link center" onClick={() => setDraft(null)}>Anulo</button>
          </form>
        </Dialog>
      )}
      {addingRegister && (
        <Dialog title="Arkë e re" onClose={() => setAddingRegister(false)}>
          <form className="form" onSubmit={event => {
            event.preventDefault()
            pair.mutate({ name: String(new FormData(event.currentTarget).get('name')) })
          }}>
            <label className="field">Emri<input name="name" defaultValue={`Arka ${registers.data.length + 1}`} maxLength={40} required pattern=".*\S.*" /></label>
            {pair.error && <p className="error-text" role="alert">{staffError(pair.error)}</p>}
            <button className="button primary" disabled={pair.isPending}>Merr kodin</button>
            <button type="button" className="link center" onClick={() => setAddingRegister(false)}>Anulo</button>
          </form>
        </Dialog>
      )}
      {pairing && (
        <Dialog title={`Lidh telefonin me: ${pairing.registerName}`} onClose={() => setPairing(null)}>
          <p className="muted">Hap <strong className="ink">{window.location.host}/stafi</strong> në telefonin e arkës dhe shkruaj këtë kod. Vlen deri në {time(pairing.expiresAt)} dhe shfaqet vetëm tani.</p>
          <p className="pairing-code">{pairing.code}</p>
          <button className="button dark" onClick={() => setPairing(null)}>U krye</button>
        </Dialog>
      )}
      {removing && (
        <Dialog title={`Hiq: ${removing.name}`} onClose={() => setRemoving(null)}>
          <p className="muted">Telefoni shkëputet menjëherë. Vizitat e regjistruara mbeten.</p>
          {removeRegister.error && <p className="error-text" role="alert">{staffError(removeRegister.error)}</p>}
          <button className="button danger" disabled={removeRegister.isPending} onClick={() => removeRegister.mutate(removing.id)}>Hiqe arkën</button>
          <button className="link center" onClick={() => setRemoving(null)}>Anulo</button>
        </Dialog>
      )}
    </>
  )
}
