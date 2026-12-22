import { lazy, Suspense } from 'react'
import { Navigate, Route, Routes } from 'react-router'
import { Loading } from './components/Feedback'
import { CardPage } from './customer/CardPage'
import { CodePage } from './customer/CodePage'
import { CustomerLayout } from './customer/CustomerLayout'
import { HistoryPage } from './customer/HistoryPage'
import { LegalPage } from './customer/LegalPage'
import { LoginPage } from './customer/LoginPage'
import { MyDataPage } from './customer/MyDataPage'
import { RegisterPage } from './customer/RegisterPage'
import { WelcomePage } from './customer/WelcomePage'

// Klienti në telefon nuk shkarkon kodin e stafit dhe të pronarit.
const StaffApp = lazy(() => import('./staff/StaffApp'))
const OwnerApp = lazy(() => import('./owner/OwnerApp'))

export function App() {
  return (
    <Suspense fallback={<Loading />}>
      <Routes>
        <Route index element={<WelcomePage />} />
        <Route path="regjistrohu" element={<RegisterPage />} />
        <Route path="hyr" element={<LoginPage />} />
        <Route path="kodi" element={<CodePage />} />
        <Route path="karta" element={<CustomerLayout />}>
          <Route index element={<CardPage />} />
          <Route path="historiku" element={<HistoryPage />} />
          <Route path="te-dhenat" element={<MyDataPage />} />
        </Route>
        <Route path="privatesia" element={<LegalPage page="privacy" />} />
        <Route path="kushtet" element={<LegalPage page="terms" />} />
        <Route path="stafi" element={<StaffApp />} />
        <Route path="paneli/*" element={<OwnerApp />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Suspense>
  )
}
