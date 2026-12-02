import { CheckCircle2, Loader2, Mail, Save, User as UserIcon } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { extractErrorMessage } from '../api'
import { RoleBadge } from '../components/StatusBadge'
import { useAuth } from '../context/useAuth'
import { useToast } from '../context/useToast'
import type { User } from '../types'
import { formatDate } from '../utils/formatters'

function ProfileForm({ user }: { user: User }) {
  const { updateProfile } = useAuth()
  const { showToast } = useToast()

  const [name, setName] = useState(user.name)
  const [phone, setPhone] = useState(user.phone || '')
  const [address, setAddress] = useState(user.address || '')
  const [farmName, setFarmName] = useState(user.farmName || '')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    if (name.trim().length < 2) {
      setError('Full name must be at least 2 characters.')
      return
    }

    setSaving(true)
    try {
      await updateProfile({
        name: name.trim(),
        phone: phone.trim(),
        address: address.trim(),
        farmName: user.role === 'FARMER' ? farmName.trim() : undefined,
      })
      showToast('Profile updated successfully!', 'success')
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to update profile'))
    } finally {
      setSaving(false)
    }
  }

  return (
    <>
      {error && <div className="vh-alert-error mt-5">{error}</div>}

      <form onSubmit={handleSubmit} className="mt-6 space-y-4">
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="prof-name" className="mb-1 block text-sm font-medium text-stone-700">
              Full Name *
            </label>
            <input
              id="prof-name"
              type="text"
              required
              minLength={2}
              maxLength={120}
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="vh-input"
            />
          </div>

          <div>
            <label htmlFor="prof-phone" className="mb-1 block text-sm font-medium text-stone-700">
              Phone Number
            </label>
            <input
              id="prof-phone"
              type="tel"
              maxLength={30}
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              placeholder="Add contact phone"
              className="vh-input"
            />
          </div>
        </div>

        {user.role === 'FARMER' && (
          <div>
            <label htmlFor="prof-farm" className="mb-1 block text-sm font-medium text-stone-700">
              Farm Name
            </label>
            <input
              id="prof-farm"
              type="text"
              maxLength={160}
              value={farmName}
              onChange={(e) => setFarmName(e.target.value)}
              placeholder="Your farm display name"
              className="vh-input"
            />
          </div>
        )}

        <div>
          <label htmlFor="prof-address" className="mb-1 block text-sm font-medium text-stone-700">
            {user.role === 'FARMER' ? 'Farm Address' : 'Default Delivery Address'}
          </label>
          <textarea
            id="prof-address"
            rows={3}
            maxLength={500}
            value={address}
            onChange={(e) => setAddress(e.target.value)}
            placeholder="Enter street, city, and postal code"
            className="vh-input"
          />
        </div>

        <div className="flex items-center justify-between pt-2">
          <span className="text-xs text-stone-500">Joined {formatDate(user.createdAt)}</span>
          <button type="submit" disabled={saving} className="vh-btn-primary px-5">
            {saving ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />}
            {saving ? 'Saving...' : 'Save Changes'}
          </button>
        </div>
      </form>
    </>
  )
}

export function ProfilePage() {
  const { user } = useAuth()
  if (!user) return null

  return (
    <div className="mx-auto max-w-2xl px-4 py-10">
      <div className="rounded-2xl border border-stone-200 bg-white p-8 shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-stone-200 pb-6">
          <div className="flex items-center gap-4">
            <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-brand-100 text-brand-800">
              <UserIcon className="h-7 w-7" />
            </div>
            <div>
              <h1 className="text-xl font-bold text-stone-900">{user.name}</h1>
              <div className="mt-1 flex flex-wrap items-center gap-2 text-xs text-stone-500">
                <span className="inline-flex items-center gap-1">
                  <Mail className="h-3.5 w-3.5" />
                  {user.email}
                </span>
                <RoleBadge role={user.role} />
              </div>
            </div>
          </div>

          <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-50 px-3 py-1 text-xs font-medium text-emerald-700">
            <CheckCircle2 className="h-3.5 w-3.5" />
            Active Account
          </span>
        </div>

        <ProfileForm key={user.id} user={user} />
      </div>
    </div>
  )
}
