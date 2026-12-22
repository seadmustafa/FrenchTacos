import { useMutation, useQueryClient } from '@tanstack/react-query'
import { api } from '../api/client'
import { Logo } from '../components/Brand'
import { staffError } from '../staff/staffError'

export function OwnerLogin() {
  const queryClient = useQueryClient()
  const login = useMutation({
    mutationFn: (form: FormData) => api.post('/owner/login', { email: form.get('email'), password: form.get('password') }),
    onSuccess: () => queryClient.resetQueries({ queryKey: ['owner-me'] }),
  })
  return (
    <main className="owner-login">
      <form className="panel form" onSubmit={event => {
        event.preventDefault()
        login.mutate(new FormData(event.currentTarget))
      }}>
        <Logo size={26} />
        <h1 className="display">Paneli i pronarit</h1>
        <label className="field">Email<input name="email" type="email" autoComplete="username" required /></label>
        <label className="field">Fjalëkalimi<input name="password" type="password" autoComplete="current-password" maxLength={72} required /></label>
        {login.error && <p className="error-text" role="alert">{staffError(login.error)}</p>}
        <button className="button primary" disabled={login.isPending}>Hyr</button>
      </form>
    </main>
  )
}
