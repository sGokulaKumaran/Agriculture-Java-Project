import { Loader2, ShieldAlert } from 'lucide-react'
import type { ReactNode } from 'react'
import { Link, Navigate, useLocation } from 'react-router-dom'
import { useAuth } from '../context/useAuth'
import type { UserRole } from '../types'
import { getHomePathForRole } from '../utils/rolePaths'

interface ProtectedRouteProps {
  children: ReactNode
  allowedRoles?: UserRole[]
}

export function ProtectedRoute({ children, allowedRoles }: ProtectedRouteProps) {
  const { isAuthenticated, user, loading } = useAuth()
  const location = useLocation()

  if (loading) {
    return (
      <div className="flex min-h-[60vh] items-center justify-center">
        <div className="flex items-center gap-3 text-sm font-medium text-stone-600">
          <Loader2 className="h-5 w-5 animate-spin text-brand-700" />
          Restoring your VayalHub session...
        </div>
      </div>
    )
  }

  if (!isAuthenticated || !user) {
    return <Navigate to="/login" state={{ from: location }} replace />
  }

  if (allowedRoles && !allowedRoles.includes(user.role)) {
    const fallback = getHomePathForRole(user.role)
    return (
      <div className="mx-auto my-16 max-w-md rounded-2xl border border-amber-200 bg-white p-8 text-center shadow-sm">
        <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-full bg-amber-100 text-amber-700">
          <ShieldAlert className="h-6 w-6" />
        </div>
        <h2 className="text-lg font-semibold text-stone-900">Access Restricted</h2>
        <p className="mt-2 text-sm text-stone-600">
          Your current role (<span className="font-medium">{user.role}</span>) does not have access to this page.
        </p>
        <Link
          to={fallback}
          className="mt-6 inline-flex items-center justify-center rounded-xl bg-brand-800 px-5 py-2.5 text-sm font-medium text-white transition hover:bg-brand-900"
        >
          Go to Your Dashboard
        </Link>
      </div>
    )
  }

  return <>{children}</>
}
