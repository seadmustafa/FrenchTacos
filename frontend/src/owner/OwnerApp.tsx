import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { NavLink, Navigate, Route, Routes } from 'react-router'
import { ApiError, api } from '../api/client'
import { Logo } from '../components/Brand'
import { LoadFailed, Loading } from '../components/Feedback'
import { CustomersPage } from './CustomersPage'
import { DashboardPage } from './DashboardPage'
import { OwnerLogin } from './OwnerLogin'
import { PrivacyPage } from './PrivacyPage'
import { ProductsPage } from './ProductsPage'
import { StaffPage } from './StaffPage'

export default function OwnerApp() {
  const queryClient = useQueryClient()
  const me = useQuery({ queryKey: ['owner-me'], queryFn: () => api.get<{ name: string }>('/owner/me') })
  const logout = useMutation({
    mutationFn: () => api.post('/owner/logout'),
    onSuccess: () => {
      queryClient.removeQueries({ queryKey: ['owner'] })
      return queryClient.resetQueries({ queryKey: ['owner-me'] })
    },
  })

  if (me.error instanceof ApiError && me.error.status === 401) return <OwnerLogin />
  if (me.isPending) return <Loading />
  if (!me.data) return <LoadFailed error={me.error} retry={() => me.refetch()} />

  return (
    <div className="owner">
      <aside>
        <div><Logo size={25} /><p>Paneli i pronarit</p></div>
        <nav aria-label="Paneli">
          <NavLink to="/paneli" end>Përmbledhje</NavLink>
          <NavLink to="/paneli/klientet">Klientët</NavLink>
          <NavLink to="/paneli/produktet">Produktet</NavLink>
          <NavLink to="/paneli/stafi">Stafi</NavLink>
          <NavLink to="/paneli/privatesia">Privatësia</NavLink>
        </nav>
        <footer>{me.data.name}, pronar<br /><button className="link" onClick={() => logout.mutate()}>Dil</button></footer>
      </aside>
      <main>
        <Routes>
          <Route index element={<DashboardPage />} />
          <Route path="klientet" element={<CustomersPage />} />
          <Route path="produktet" element={<ProductsPage />} />
          <Route path="stafi" element={<StaffPage />} />
          <Route path="privatesia" element={<PrivacyPage />} />
          <Route path="*" element={<Navigate to="/paneli" replace />} />
        </Routes>
      </main>
    </div>
  )
}
