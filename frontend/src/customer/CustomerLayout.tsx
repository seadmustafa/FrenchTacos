import { useQuery } from '@tanstack/react-query'
import { Clock, ShieldCheck, Ticket } from 'lucide-react'
import { NavLink, Navigate, Outlet, useLocation, useOutletContext } from 'react-router'
import { ApiError, api } from '../api/client'
import type { Card } from '../api/types'
import { LoadFailed, Loading } from '../components/Feedback'
import { useI18n } from '../i18n/context'

export const useCard = () => useOutletContext<Card>()

export function CustomerLayout() {
  const { t } = useI18n()
  const onCard = useLocation().pathname === '/karta'
  // Vula e re duhet të shfaqet vetë ndërsa klienti e mban telefonin te arka.
  const card = useQuery({
    queryKey: ['card'],
    queryFn: () => api.get<Card>('/customer/card'),
    refetchInterval: onCard ? 4000 : false,
  })

  if (card.error instanceof ApiError && card.error.status === 401) return <Navigate to="/" replace />
  if (card.isPending) return <Loading />
  if (!card.data) return <LoadFailed error={card.error} retry={() => card.refetch()} />

  return (
    <div className={`phone with-tabs ${onCard && card.data.rewardReady ? 'reward' : ''}`}>
      <main className="grow"><Outlet context={card.data} /></main>
      <nav className="tabs" aria-label={t.cardTitle}>
        <NavLink to="/karta" end><Ticket size={22} aria-hidden />{t.tabCard}</NavLink>
        <NavLink to="/karta/historiku"><Clock size={22} aria-hidden />{t.tabHistory}</NavLink>
        <NavLink to="/karta/te-dhenat"><ShieldCheck size={22} aria-hidden />{t.tabData}</NavLink>
      </nav>
    </div>
  )
}
