import { Routes, Route, Navigate } from 'react-router-dom'
import { useEffect } from 'react'
import { useAuthStore } from './stores/authStore'
import { LoginPage } from './pages/auth/LoginPage'
import { DashboardPage } from './pages/dashboard/DashboardPage'
import { PatientsPage } from './pages/patients/PatientsPage'
import { PatientDetailPage } from './pages/patients/PatientDetailPage'
import { PatientCreatePage } from './pages/patients/PatientCreatePage'
import { PatientEditPage } from './pages/patients/PatientEditPage'
import { AppointmentsPage } from './pages/appointments/AppointmentsPage'
import { AppointmentCreatePage } from './pages/appointments/AppointmentCreatePage'
import { AppointmentDetailPage } from './pages/appointments/AppointmentDetailPage'
import { BillingPage } from './pages/billing/BillingPage'
import { InvoiceDetailPage } from './pages/billing/InvoiceDetailPage'
import { PaymentPage } from './pages/billing/PaymentPage'
import { SettingsPage } from './pages/settings/SettingsPage'
import { Layout } from './components/layout/Layout'
import { ProtectedRoute } from './components/auth/ProtectedRoute'

function App() {
  const { initializeAuth } = useAuthStore()

  // Initialize auth on app start - use useEffect to avoid infinite render loop
  useEffect(() => {
    initializeAuth()
  }, [initializeAuth])

  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />

      <Route element={<ProtectedRoute />}>
        <Route element={<Layout />}>
          <Route path="/" element={<Navigate to="/dashboard" replace />} />
          <Route path="/dashboard" element={<DashboardPage />} />

          <Route path="/patients" element={<PatientsPage />} />
          <Route path="/patients/new" element={<PatientCreatePage />} />
          <Route path="/patients/:id" element={<PatientDetailPage />} />
          <Route path="/patients/:id/edit" element={<PatientEditPage />} />

          <Route path="/appointments" element={<AppointmentsPage />} />
          <Route path="/appointments/new" element={<AppointmentCreatePage />} />
          <Route path="/appointments/:id" element={<AppointmentDetailPage />} />

          <Route path="/billing" element={<BillingPage />} />
          <Route path="/billing/invoices/:id" element={<InvoiceDetailPage />} />
          <Route path="/billing/payments/new" element={<PaymentPage />} />

          <Route path="/settings" element={<SettingsPage />} />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/dashboard" replace />} />
    </Routes>
  )
}

export default App