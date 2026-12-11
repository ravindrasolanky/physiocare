import { useAuthStore } from '@/stores/authStore'

export function DashboardPage() {
  const { user } = useAuthStore()

  const stats = [
    { label: 'Total Patients', value: '1,234', icon: 'users', color: 'primary' },
    { label: 'Today\'s Appointments', value: '24', icon: 'calendar', color: 'info' },
    { label: 'Pending Invoices', value: '8', icon: 'credit-card', color: 'warning' },
    { label: 'Revenue This Month', value: '₹ 4,56,789', icon: 'trending-up', color: 'success' },
  ]

  const quickActions = [
    { name: 'New Patient', href: '/patients/new', icon: 'plus', permissions: ['PATIENT_CREATE'] },
    { name: 'Schedule Appointment', href: '/appointments/new', icon: 'calendar-plus', permissions: ['APPOINTMENT_CREATE'] },
    { name: 'Create Invoice', href: '/billing/invoices/new', icon: 'file-plus', permissions: ['INVOICE_CREATE'] },
    { name: 'Record Payment', href: '/billing/payments/new', icon: 'credit-card', permissions: ['PAYMENT_CREATE'] },
  ]

  const filteredActions = quickActions.filter(action =>
    action.permissions.length === 0 || action.permissions.some(p => user?.permissions.includes(p))
  )

  return (
    <div className="space-y-6">
      {/* Page Header */}
      <div className="page-header">
        <div>
          <h1 className="page-title">Dashboard</h1>
          <p className="page-subtitle">Welcome back, {user?.username}! Here's what's happening today.</p>
        </div>
      </div>

      {/* Stats Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 sm:gap-6">
        {stats.map((stat) => (
          <div key={stat.label} className="card">
            <div className="card-body">
              <div className="flex items-center justify-between">
                <div>
                  <p className="text-sm font-medium text-gray-500">{stat.label}</p>
                  <p className="mt-1 text-2xl font-bold text-gray-900">{stat.value}</p>
                </div>
                <div className={`p-3 rounded-lg bg-${stat.color}-light text-${stat.color}`}>
                  {/* Icon placeholder */}
                  <svg className="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4.354a4 4 0 110 5.292M15 21H3v-1a6 6 0 0112 0v1zm0 0h6v-1a6 6 0 00-9-5.197M13 7a4 4 0 11-8 0 4 4 0 018 0z" />
                  </svg>
                </div>
              </div>
            </div>
          </div>
        ))}
      </div>

      {/* Quick Actions */}
      <div className="card">
        <div className="card-header">
          <h2 className="text-lg font-semibold text-gray-900">Quick Actions</h2>
        </div>
        <div className="card-body">
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
            {filteredActions.map((action) => (
              <a
                key={action.name}
                href={action.href}
                className="flex flex-col items-center gap-2 p-4 rounded-lg border border-gray-200 hover:border-primary hover:bg-primary-light transition-colors text-center"
              >
                <div className="p-2 rounded-lg bg-primary-light text-primary">
                  <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4v16m8-8H4" />
                  </svg>
                </div>
                <span className="text-sm font-medium text-gray-700">{action.name}</span>
              </a>
            ))}
          </div>
        </div>
      </div>

      {/* Recent Activity Placeholder */}
      <div className="card">
        <div className="card-header flex items-center justify-between">
          <h2 className="text-lg font-semibold text-gray-900">Recent Activity</h2>
          <a href="/activity" className="text-sm text-primary hover:underline">View all</a>
        </div>
        <div className="card-body">
          <div className="text-center py-8 text-gray-500">
            <svg className="mx-auto h-12 w-12 text-gray-300" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2m-6 9l2 2 4-4" />
            </svg>
            <p className="mt-2">No recent activity</p>
            <p className="text-sm">Activity will appear here as you use the system</p>
          </div>
        </div>
      </div>
    </div>
  )
}