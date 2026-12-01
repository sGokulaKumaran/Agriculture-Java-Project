import {
  LayoutDashboard,
  LogOut,
  Menu,
  PackageCheck,
  ShieldCheck,
  ShoppingCart,
  Sprout,
  Store,
  User as UserIcon,
  X,
  type LucideIcon,
} from 'lucide-react'
import { useMemo, useState } from 'react'
import { Link, NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/useAuth'
import { useCart } from '../context/useCart'
import { useToast } from '../context/useToast'
import { RoleBadge } from './StatusBadge'

interface NavItem {
  to: string
  label: string
  icon: LucideIcon
  end?: boolean
  badge?: number
}

export function Navbar() {
  const { user, isAuthenticated, logout } = useAuth()
  const { itemCount } = useCart()
  const { showToast } = useToast()
  const navigate = useNavigate()
  const [mobileOpen, setMobileOpen] = useState(false)

  const navItems = useMemo<NavItem[]>(() => {
    const items: NavItem[] = [{ to: '/', label: 'Marketplace', icon: Store, end: true }]
    if (user?.role === 'CUSTOMER') {
      items.push(
        { to: '/cart', label: 'Cart', icon: ShoppingCart, badge: itemCount },
        { to: '/orders', label: 'My Orders', icon: PackageCheck },
      )
    } else if (user?.role === 'FARMER') {
      items.push({ to: '/farmer', label: 'Farmer Studio', icon: LayoutDashboard })
    } else if (user?.role === 'ADMIN') {
      items.push({ to: '/admin', label: 'Admin Panel', icon: ShieldCheck })
    }
    return items
  }, [user?.role, itemCount])

  const handleLogout = () => {
    logout()
    setMobileOpen(false)
    showToast('Signed out of VayalHub', 'info')
    navigate('/')
  }

  const navLinkClass = ({ isActive }: { isActive: boolean }) =>
    `inline-flex items-center gap-1.5 rounded-lg px-3 py-2 text-sm font-medium transition ${
      isActive ? 'bg-brand-100 text-brand-900' : 'text-stone-700 hover:bg-stone-100 hover:text-stone-900'
    }`

  const renderNavLinks = (onSelect?: () => void) =>
    navItems.map((item) => {
      const Icon = item.icon
      return (
        <NavLink key={item.to} to={item.to} end={item.end} className={navLinkClass} onClick={onSelect}>
          <Icon className="h-4 w-4" />
          {item.label}
          {item.badge !== undefined && item.badge > 0 && (
            <span className="ml-0.5 rounded-full bg-harvest-600 px-2 py-0.5 text-xs font-bold text-white">
              {item.badge}
            </span>
          )}
        </NavLink>
      )
    })

  return (
    <header className="sticky top-0 z-40 border-b border-stone-200/80 bg-white/95 backdrop-blur">
      <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-3 sm:px-6 lg:px-8">
        <Link to="/" className="flex items-center gap-2.5">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-800 text-white shadow-sm">
            <Sprout className="h-5 w-5" />
          </div>
          <div>
            <span className="text-lg font-bold tracking-tight text-stone-900">VayalHub</span>
            <span className="block text-[11px] font-medium leading-none text-brand-700">Farm-to-Table Market</span>
          </div>
        </Link>

        {/* Desktop navigation */}
        <nav className="hidden items-center gap-1 md:flex">{renderNavLinks()}</nav>

        {/* Desktop auth actions */}
        <div className="hidden items-center gap-3 md:flex">
          {isAuthenticated && user ? (
            <>
              <NavLink to="/profile" className={navLinkClass}>
                <UserIcon className="h-4 w-4" />
                <span className="max-w-[140px] truncate">{user.name}</span>
                <RoleBadge role={user.role} />
              </NavLink>
              <button
                type="button"
                onClick={handleLogout}
                className="inline-flex items-center gap-1.5 rounded-lg border border-stone-200 px-3 py-2 text-sm font-medium text-stone-700 transition hover:bg-stone-100"
              >
                <LogOut className="h-4 w-4" />
                Logout
              </button>
            </>
          ) : (
            <>
              <Link
                to="/login"
                className="rounded-lg px-3.5 py-2 text-sm font-medium text-stone-700 transition hover:bg-stone-100"
              >
                Login
              </Link>
              <Link
                to="/register"
                className="rounded-xl bg-brand-800 px-4 py-2 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-900"
              >
                Create Account
              </Link>
            </>
          )}
        </div>

        {/* Mobile menu button */}
        <button
          type="button"
          onClick={() => setMobileOpen((prev) => !prev)}
          className="rounded-lg p-2 text-stone-700 hover:bg-stone-100 md:hidden"
          aria-label="Toggle navigation menu"
          aria-expanded={mobileOpen}
        >
          {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
        </button>
      </div>

      {/* Mobile drawer */}
      {mobileOpen && (
        <div className="border-t border-stone-200 bg-white px-4 py-3 md:hidden">
          <div className="flex flex-col gap-1">
            {renderNavLinks(() => setMobileOpen(false))}

            <div className="my-2 border-t border-stone-100" />

            {isAuthenticated && user ? (
              <>
                <NavLink to="/profile" className={navLinkClass} onClick={() => setMobileOpen(false)}>
                  <UserIcon className="h-4 w-4" />
                  <span>{user.name}</span>
                  <RoleBadge role={user.role} />
                </NavLink>
                <button
                  type="button"
                  onClick={handleLogout}
                  className="inline-flex items-center gap-2 rounded-lg px-3 py-2 text-left text-sm font-medium text-red-700 hover:bg-red-50"
                >
                  <LogOut className="h-4 w-4" />
                  Logout
                </button>
              </>
            ) : (
              <div className="flex gap-2 pt-1">
                <Link
                  to="/login"
                  onClick={() => setMobileOpen(false)}
                  className="flex-1 rounded-lg border border-stone-200 px-3 py-2 text-center text-sm font-medium text-stone-700"
                >
                  Login
                </Link>
                <Link
                  to="/register"
                  onClick={() => setMobileOpen(false)}
                  className="flex-1 rounded-lg bg-brand-800 px-3 py-2 text-center text-sm font-semibold text-white"
                >
                  Register
                </Link>
              </div>
            )}
          </div>
        </div>
      )}
    </header>
  )
}
