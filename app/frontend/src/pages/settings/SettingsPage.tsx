import { useAuthStore } from '@/stores/authStore'

export function SettingsPage() {
  const { user } = useAuthStore()

  return (
    <div className="space-y-6">
      <div className="page-header">
        <div>
          <h1 className="page-title">Settings</h1>
          <p className="page-subtitle">Manage your account and system preferences</p>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="text-lg font-semibold text-gray-900">Account Information</h2>
        </div>
        <div className="card-body">
          <dl className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <dt className="text-sm font-medium text-gray-500">Username</dt>
              <dd className="mt-1 text-sm text-gray-900">{user?.username}</dd>
            </div>
            <div>
              <dt className="text-sm font-medium text-gray-500">Clinic ID</dt>
              <dd className="mt-1 text-sm text-gray-900">{user?.clinicId}</dd>
            </div>
            <div>
              <dt className="text-sm font-medium text-gray-500">User ID</dt>
              <dd className="mt-1 text-sm text-gray-900">{user?.id}</dd>
            </div>
            <div>
              <dt className="text-sm font-medium text-gray-500">Permissions</dt>
              <dd className="mt-1 text-sm text-gray-900 flex flex-wrap gap-1">
                {user?.permissions.map((perm, i) => (
                  <span key={i} className="badge-primary">{perm}</span>
                ))}
              </dd>
            </div>
          </dl>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="text-lg font-semibold text-gray-900">System Settings</h2>
        </div>
        <div className="card-body">
          <div className="space-y-4">
            <div>
              <label className="label">Clinic Name</label>
              <input type="text" className="input" defaultValue="PhysioCare Clinic" disabled />
            </div>
            <div>
              <label className="label">Timezone</label>
              <select className="input" defaultValue="Asia/Kolkata" disabled>
                <option value="Asia/Kolkata">Asia/Kolkata (IST)</option>
                <option value="UTC">UTC</option>
              </select>
            </div>
            <div>
              <label className="label">Currency</label>
              <select className="input" defaultValue="INR" disabled>
                <option value="INR">Indian Rupee (₹)</option>
                <option value="USD">US Dollar ($)</option>
              </select>
            </div>
            <p className="text-sm text-gray-500">Settings are read-only in this demo. Full implementation coming in Phase 2.</p>
          </div>
        </div>
      </div>
    </div>
  )
}