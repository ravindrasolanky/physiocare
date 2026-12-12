import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuthStore } from '@/stores/authStore'

interface ProtectedRouteProps {
  requiredPermissions?: string[]
  requiredRoles?: string[]
}

export function ProtectedRoute({
  requiredPermissions = [],
  requiredRoles = []
}: ProtectedRouteProps) {
  const { isAuthenticated, isLoading, user } = useAuthStore()
  const location = useLocation()

  if (isLoading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-50">
        <div data-testid="loading" className="animate-spin rounded-full h-12 w-12 border-4 border-primary border-t-transparent"></div>
      </div>
    )
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location }} replace />
  }

  // Check role-based access
  if (requiredRoles.length > 0 && user) {
    const hasRole = requiredRoles.some(role =>
      user.permissions.includes(role) || user.permissions.includes(`ROLE_${role}`)
    )
    if (!hasRole) {
      return <Navigate to="/dashboard" replace />
    }
  }

  // Check permission-based access
  if (requiredPermissions.length > 0 && user) {
    const hasPermission = requiredPermissions.some(permission =>
      user.permissions.includes(permission)
    )
    if (!hasPermission) {
      return <Navigate to="/dashboard" replace />
    }
  }

  return <Outlet />
}