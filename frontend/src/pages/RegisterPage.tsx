import { Loader2, ShoppingBag, Tractor, UserPlus } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { extractErrorMessage } from '../api'
import { useAuth } from '../context/useAuth'
import { useToast } from '../context/useToast'
import { getHomePathForRole } from '../utils/rolePaths'

export function RegisterPage() {
  const { register } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [role, setRole] = useState<'CUSTOMER' | 'FARMER'>('CUSTOMER')
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [phone, setPhone] = useState('')
  const [address, setAddress] = useState('')
  const [farmName, setFarmName] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)

    if (name.trim().length < 2) {
      setError('Full name must be at least 2 characters.')
      return
    }
    if (password.length < 6) {
      setError('Password must be at least 6 characters.')
      return
    }
    if (role === 'FARMER' && !farmName.trim()) {
      setError('Please enter your farm name so buyers recognize your produce.')
      return
    }

    setSubmitting(true)
    try {
      const createdUser = await register({
        name: name.trim(),
        email: email.trim(),
        password,
        role,
        phone: phone.trim() || undefined,
        address: address.trim() || undefined,
        farmName: role === 'FARMER' ? farmName.trim() : undefined,
      })
      showToast('Account created! Welcome to VayalHub.', 'success')
      navigate(getHomePathForRole(createdUser.role), { replace: true })
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not complete registration'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="mx-auto max-w-lg px-4 py-10">
      <div className="rounded-2xl border border-stone-200 bg-white p-8 shadow-sm">
        <div className="mb-6 text-center">
          <h1 className="text-2xl font-bold text-stone-900">Create your VayalHub account</h1>
          <p className="mt-1 text-sm text-stone-600">Join as a buyer or sell directly from your farm</p>
        </div>

        {/* Role selector */}
        <div className="mb-5 grid grid-cols-2 gap-3">
          <button
            type="button"
            onClick={() => setRole('CUSTOMER')}
            className={`flex flex-col items-center gap-1.5 rounded-xl border p-3.5 text-sm font-semibold transition ${
              role === 'CUSTOMER'
                ? 'border-brand-700 bg-brand-50 text-brand-900 ring-2 ring-brand-100'
                : 'border-stone-200 text-stone-600 hover:bg-stone-50'
            }`}
          >
            <ShoppingBag className="h-5 w-5" />
            Customer
            <span className="text-[11px] font-normal text-stone-500">Browse &amp; buy produce</span>
          </button>

          <button
            type="button"
            onClick={() => setRole('FARMER')}
            className={`flex flex-col items-center gap-1.5 rounded-xl border p-3.5 text-sm font-semibold transition ${
              role === 'FARMER'
                ? 'border-brand-700 bg-brand-50 text-brand-900 ring-2 ring-brand-100'
                : 'border-stone-200 text-stone-600 hover:bg-stone-50'
            }`}
          >
            <Tractor className="h-5 w-5" />
            Farmer
            <span className="text-[11px] font-normal text-stone-500">List &amp; fulfill harvests</span>
          </button>
        </div>

        {error && <div className="vh-alert-error mb-4">{error}</div>}

        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="reg-name" className="mb-1 block text-sm font-medium text-stone-700">
                Full Name *
              </label>
              <input
                id="reg-name"
                type="text"
                required
                minLength={2}
                maxLength={120}
                value={name}
                onChange={(e) => setName(e.target.value)}
                placeholder="e.g. Karthik Sundaram"
                className="vh-input"
              />
            </div>

            <div>
              <label htmlFor="reg-phone" className="mb-1 block text-sm font-medium text-stone-700">
                Phone Number
              </label>
              <input
                id="reg-phone"
                type="tel"
                maxLength={30}
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                placeholder="9876543210"
                className="vh-input"
              />
            </div>
          </div>

          {role === 'FARMER' && (
            <div>
              <label htmlFor="reg-farm" className="mb-1 block text-sm font-medium text-stone-700">
                Farm / Store Name *
              </label>
              <input
                id="reg-farm"
                type="text"
                required
                maxLength={160}
                value={farmName}
                onChange={(e) => setFarmName(e.target.value)}
                placeholder="e.g. Kaveri Natural Farms"
                className="vh-input"
              />
            </div>
          )}

          <div>
            <label htmlFor="reg-email" className="mb-1 block text-sm font-medium text-stone-700">
              Email Address *
            </label>
            <input
              id="reg-email"
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="you@example.com"
              className="vh-input"
            />
          </div>

          <div>
            <label htmlFor="reg-password" className="mb-1 block text-sm font-medium text-stone-700">
              Password *
            </label>
            <input
              id="reg-password"
              type="password"
              required
              minLength={6}
              maxLength={100}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Minimum 6 characters"
              className="vh-input"
            />
          </div>

          <div>
            <label htmlFor="reg-address" className="mb-1 block text-sm font-medium text-stone-700">
              {role === 'FARMER' ? 'Farm Location / Address' : 'Delivery Address'}
            </label>
            <textarea
              id="reg-address"
              rows={2}
              maxLength={500}
              value={address}
              onChange={(e) => setAddress(e.target.value)}
              placeholder="Street, city, state"
              className="vh-input"
            />
          </div>

          <button type="submit" disabled={submitting} className="vh-btn-primary w-full">
            {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <UserPlus className="h-4 w-4" />}
            {submitting ? 'Creating account...' : `Register as ${role === 'FARMER' ? 'Farmer' : 'Customer'}`}
          </button>
        </form>

        <p className="mt-6 text-center text-sm text-stone-600">
          Already have an account?{' '}
          <Link to="/login" className="font-semibold text-brand-800 hover:underline">
            Sign in
          </Link>
        </p>
      </div>
    </div>
  )
}
