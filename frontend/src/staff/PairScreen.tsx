import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Link } from 'react-router'
import { api } from '../api/client'
import { Logo } from '../components/Brand'
import { staffError } from './staffError'

export function PairScreen() {
  const queryClient = useQueryClient()
  const pair = useMutation({
    mutationFn: (code: FormDataEntryValue | null) => api.post('/register/pair', { code }),
    onSuccess: () => queryClient.resetQueries({ queryKey: ['roster'] }),
  })
  return (
    <main className="pad grow form staff-pad">
      <header className="staff-top"><span><Logo size={22} /><strong>Stafi</strong></span></header>
      <h1 className="display">Lidhe këtë telefon</h1>
      <p className="muted lead">Bëhet vetëm një herë. Kodin e jep pronari te Paneli, faqja Stafi.</p>
      <form className="form" onSubmit={event => {
        event.preventDefault()
        pair.mutate(new FormData(event.currentTarget).get('code'))
      }}>
        <label className="field">Kodi i arkës
          <input name="code" className="code-input" autoComplete="off" autoCapitalize="characters" maxLength={20} required />
        </label>
        {pair.error && <p className="error-text" role="alert">{staffError(pair.error)}</p>}
        <button className="button primary" disabled={pair.isPending}>Lidh telefonin</button>
      </form>
      <div className="bottom"><Link className="link center" to="/paneli">Pronari? Hap panelin</Link></div>
    </main>
  )
}
