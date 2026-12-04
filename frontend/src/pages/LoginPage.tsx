import { Eye, EyeOff, Loader2, LogIn, Sprout } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { extractErrorMessage } from '../api'
import { useAuth } from '../context/useAuth'
import { useToast } from '../context/useToast'
import { resolvePostLoginPath } from '../utils/rolePaths'

const DEMO_ACCOUNTS = [
  { label: 'Divya Krishnan (Default Buyer)', email: 'customer@vayalhub.com', password: 'Customer@123', badge: 'Buyer · Chennai' },
  { label: 'Arun Prakash', email: 'arun.buyer@vayalhub.com', password: 'Customer@123', badge: 'Buyer · Coimbatore' },
  { label: 'Meena Subramanian', email: 'meena.buyer@vayalhub.com', password: 'Customer@123', badge: 'Buyer · Madurai' },
  { label: 'Kaveri Natural Farms (Default Farmer)', email: 'farmer@vayalhub.com', password: 'Farmer@123', badge: 'Farmer · Pollachi' },
  { label: 'Nilgiri Orchard Collective', email: 'anitha.farm@vayalhub.com', password: 'Farmer@123', badge: 'Farmer · Coonoor' },
  { label: 'Cauvery Delta Heritage Farms', email: 'karthik.farm@vayalhub.com', password: 'Farmer@123', badge: 'Farmer · Thanjavur' },
  { label: 'Erode Spice & Turmeric Guild', email: 'lakshmi.farm@vayalhub.com', password: 'Farmer@123', badge: 'Farmer · Erode' },
  { label: 'Western Ghats Spice & Honey Estates', email: 'rajan.farm@vayalhub.com', password: 'Farmer@123', badge: 'Farmer · Theni' },
  { label: 'VayalHub Admin', email: 'admin@vayalhub.com', password: 'Admin@123', badge: 'Admin · Oversight' },
] as const

export function LoginPage() {
  const { login } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()
  const location = useLocation()
  const fromLocation = (location.state as { from?: { pathname?: string; search?: string; hash?: string } } | null)?.from
  const fromPath = fromLocation?.pathname
    ? `${fromLocation.pathname}${fromLocation.search || ''}${fromLocation.hash || ''}`
    : undefined

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const performLogin = async (loginEmail: string, loginPassword: string) => {
    setError(null)
    if (!loginEmail.trim() || !loginPassword) {
      setError('Please enter both email and password.')
      return
    }

    setSubmitting(true)
    try {
      const loggedInUser = await login({ email: loginEmail.trim(), password: loginPassword })
      showToast(`Welcome back, ${loggedInUser.name}!`, 'success')
      navigate(resolvePostLoginPath(loggedInUser.role, fromPath), { replace: true })
    } catch (err) {
      setError(extractErrorMessage(err, 'Invalid email or password'))
    } finally {
      setSubmitting(false)
    }
  }

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault()
    void performLogin(email, password)
  }

  const handleDemoLogin = (demoEmail: string, demoPassword: string) => {
    setEmail(demoEmail)
    setPassword(demoPassword)
    void performLogin(demoEmail, demoPassword)
  }

  return (
    <div className="mx-auto flex max-w-xl flex-col justify-center px-4 py-12">
      <div className="rounded-2xl border border-stone-200 bg-white p-8 shadow-sm">
        <div className="mb-6 text-center">
          <div className="mx-auto mb-3 flex h-12 w-12 items-center justify-center rounded-2xl bg-brand-100 text-brand-800">
            <Sprout className="h-6 w-6" />
          </div>
          <h1 className="text-2xl font-bold text-stone-900">Sign in to VayalHub</h1>
          <p className="mt-1 text-sm text-stone-600">Fresh produce direct from verified farmers</p>
        </div>

        {error && <div className="vh-alert-error mb-4">{error}</div>}

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label htmlFor="login-email" className="mb-1.5 block text-sm font-medium text-stone-700">
              Email Address
            </label>
            <input
              id="login-email"
              type="email"
              autoComplete="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="you@example.com"
              className="vh-input"
            />
          </div>

          <div>
            <label htmlFor="login-password" className="mb-1.5 block text-sm font-medium text-stone-700">
              Password
            </label>
            <div className="relative">
              <input
                id="login-password"
                type={showPassword ? 'text' : 'password'}
                autoComplete="current-password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Enter your password"
                className="vh-input pr-10"
              />
              <button
                type="button"
                onClick={() => setShowPassword((prev) => !prev)}
                className="absolute right-3 top-1/2 -translate-y-1/2 text-stone-400 hover:text-stone-700"
                aria-label={showPassword ? 'Hide password' : 'Show password'}
              >
                {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
              </button>
            </div>
          </div>

          <button type="submit" disabled={submitting} className="vh-btn-primary w-full">
            {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <LogIn className="h-4 w-4" />}
            {submitting ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <div className="mt-6 border-t border-stone-200 pt-5">
          <p className="mb-2.5 text-xs font-semibold uppercase tracking-wider text-stone-500">
            One-Click Demo Accounts
          </p>
          <div className="grid gap-2 sm:grid-cols-2">
            {DEMO_ACCOUNTS.map((demo) => (
              <button
                key={demo.email}
                type="button"
                disabled={submitting}
                onClick={() => handleDemoLogin(demo.email, demo.password)}
                className="flex items-center justify-between gap-2 rounded-xl border border-stone-200 bg-stone-50 px-3 py-2 text-left text-xs transition hover:border-brand-600 hover:bg-brand-50 disabled:opacity-60"
              >
                <div className="min-w-0">
                  <span className="block truncate font-semibold text-stone-900">{demo.label}</span>
                  <span className="block truncate text-stone-500">{demo.email}</span>
                </div>
                <span className="shrink-0 rounded-full bg-white px-2 py-0.5 text-[11px] font-medium text-brand-800 shadow-xs">
                  {demo.badge}
                </span>
              </button>
            ))}
          </div>
        </div>

        <p className="mt-6 text-center text-sm text-stone-600">
          New to VayalHub?{' '}
          <Link to="/register" className="font-semibold text-brand-800 hover:underline">
            Create an account
          </Link>
        </p>
      </div>
    </div>
  )
}
