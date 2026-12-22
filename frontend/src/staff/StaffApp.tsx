import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { ApiError, api } from '../api/client'
import type { CustomerCard, Receipt, Roster, StaffMe } from '../api/types'
import { LoadFailed, Loading } from '../components/Feedback'
import { DoneScreen } from './DoneScreen'
import { OrderScreen } from './OrderScreen'
import { PairScreen } from './PairScreen'
import { PinScreen } from './PinScreen'
import { ScanScreen } from './ScanScreen'

const unauthorized = (error: unknown) => error instanceof ApiError && error.status === 401

type Step = { name: 'scan' } | { name: 'order'; card: CustomerCard } | { name: 'done'; receipt: Receipt }

/** Rrjedha e arkës: lidh telefonin, PIN, skano, zgjidh produktin, konfirmo. */
export default function StaffApp() {
  return <div className="phone staff"><StaffFlow /></div>
}

function StaffFlow() {
  const queryClient = useQueryClient()
  const [step, setStep] = useState<Step>({ name: 'scan' })
  const me = useQuery({ queryKey: ['staff-me'], queryFn: () => api.get<StaffMe>('/staff/me'), refetchInterval: 60_000 })
  const signedOut = unauthorized(me.error)
  const roster = useQuery({ queryKey: ['roster'], queryFn: () => api.get<Roster>('/register/roster'), enabled: signedOut })
  const logout = useMutation({
    mutationFn: () => api.post('/staff/logout'),
    onSuccess: () => queryClient.resetQueries({ queryKey: ['staff-me'] }),
  })

  useEffect(() => {
    if (signedOut) setStep({ name: 'scan' })
  }, [signedOut])

  if (signedOut) {
    if (unauthorized(roster.error)) return <PairScreen />
    if (roster.isPending) return <Loading />
    if (!roster.data) return <LoadFailed error={roster.error} retry={() => roster.refetch()} />
    return <PinScreen roster={roster.data} />
  }
  if (me.isPending) return <Loading />
  if (!me.data) return <LoadFailed error={me.error} retry={() => me.refetch()} />

  const scanNext = () => {
    void queryClient.invalidateQueries({ queryKey: ['staff-me'] })
    setStep({ name: 'scan' })
  }
  switch (step.name) {
    case 'scan':
      return <ScanScreen me={me.data} onFound={card => setStep({ name: 'order', card })} onLogout={() => logout.mutate()} />
    case 'order':
      return <OrderScreen card={step.card} onCancel={scanNext} onDone={receipt => setStep({ name: 'done', receipt })} />
    case 'done':
      return <DoneScreen me={me.data} receipt={step.receipt} onNext={scanNext} />
  }
}
