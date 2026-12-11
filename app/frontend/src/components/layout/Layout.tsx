import { Outlet, useLocation } from 'react-router-dom'
import { useAuthStore } from '@/stores/authStore'
import { Sidebar } from './Sidebar'
import { Header } from './Header'

const navigation = [
  { name: 'Dashboard', href: '/dashboard', icon: 'dashboard', permissions: [] },
  { name: 'Patients', href: '/patients', icon: 'users', permissions: ['PATIENT_READ'] },
  { name: 'Appointments', href: '/appointments', icon: 'calendar', permissions: ['APPOINTMENT_READ'] },
  { name: 'Billing', href: '/billing', icon: 'credit-card', permissions: ['INVOICE_READ', 'PAYMENT_READ', 'PACKAGE_READ'] },
  { name: 'Exercises', href: '/exercises', icon: 'book-open', permissions: ['EXERCISE_READ'] },
  { name: 'Equipment', href: '/equipment', icon: 'tool', permissions: ['EQUIPMENT_READ'] },
  { name: 'Reports', href: '/reports', icon: 'bar-chart', permissions: ['REPORT_READ'] },
  { name: 'Settings', href: '/settings', icon: 'settings', permissions: ['SETTINGS_READ'] },
]

export function Layout() {
  const { user, logout } = useAuthStore()
  const location = useLocation()

  const filteredNavigation = navigation.filter((item) => {
    if (item.permissions.length === 0) return true
    return item.permissions.some((p) => user?.permissions.includes(p))
  })

  const getRoleDisplay = () => {
    if (!user) return ''
    if (user.permissions.includes('ROLE_ADMIN') || user.permissions.includes('ADMIN')) return 'Administrator'
    if (user.permissions.includes('ROLE_THERAPIST') || user.permissions.includes('THERAPIST')) return 'Therapist'
    if (user.permissions.includes('ROLE_RECEPTIONIST') || user.permissions.includes('RECEPTIONIST')) return 'Receptionist'
    if (user.permissions.includes('ROLE_ACCOUNTANT') || user.permissions.includes('ACCOUNTANT')) return 'Accountant'
    if (user.permissions.includes('ROLE_PATIENT') || user.permissions.includes('PATIENT')) return 'Patient'
    return 'User'
  }

  return (
    <div className="min-h-screen bg-gray-50">
      <Sidebar navigation={filteredNavigation} currentPath={location.pathname} />
      <div className="lg:pl-64 flex flex-col min-h-screen">
        <Header user={user} onLogout={logout} roleDisplay={getRoleDisplay()} />
        <main className="flex-1 p-6 lg:p-8">
          <Outlet />
        </main>
      </div>
    </div>
  )
}