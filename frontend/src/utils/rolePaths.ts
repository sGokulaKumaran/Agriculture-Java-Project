import type { UserRole } from '../types'

export function getHomePathForRole(role?: UserRole): string {
  if (role === 'FARMER') return '/farmer'
  if (role === 'ADMIN') return '/admin'
  return '/'
}

export function resolvePostLoginPath(role: UserRole, fromPath?: string): string {
  const fallback = getHomePathForRole(role)
  if (!fromPath) {
    return fallback
  }
  const pathname = fromPath.split(/[?#]/)[0]
  if (!pathname || pathname === '/login' || pathname === '/register') {
    return fallback
  }
  if (pathname === '/profile') {
    return fromPath
  }
  if (role === 'FARMER') {
    return pathname.startsWith('/farmer') ? fromPath : fallback
  }
  if (role === 'ADMIN') {
    return pathname.startsWith('/admin') ? fromPath : fallback
  }
  if (pathname.startsWith('/farmer') || pathname.startsWith('/admin')) {
    return fallback
  }
  return fromPath
}
