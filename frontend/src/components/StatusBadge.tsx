import type { OrderStatus, PaymentStatus, UserRole } from '../types'

const ORDER_STATUS_STYLES: Record<OrderStatus, string> = {
  PLACED: 'bg-sky-100 text-sky-800 border-sky-200',
  CONFIRMED: 'bg-amber-100 text-amber-800 border-amber-200',
  SHIPPED: 'bg-indigo-100 text-indigo-800 border-indigo-200',
  DELIVERED: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  CANCELLED: 'bg-red-100 text-red-800 border-red-200',
}

const PAYMENT_STATUS_STYLES: Record<PaymentStatus, string> = {
  PENDING: 'bg-amber-50 text-amber-800 border-amber-200',
  PAID: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  FAILED: 'bg-red-50 text-red-800 border-red-200',
}

const ROLE_STYLES: Record<UserRole, string> = {
  CUSTOMER: 'bg-brand-100 text-brand-900 border-brand-200',
  FARMER: 'bg-amber-100 text-amber-900 border-amber-200',
  ADMIN: 'bg-stone-800 text-white border-stone-900',
}

function StatusPill({ label, toneClass }: { label: string; toneClass: string }) {
  return (
    <span className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold ${toneClass}`}>
      {label}
    </span>
  )
}

export function OrderStatusBadge({ status }: { status: OrderStatus }) {
  return <StatusPill label={status} toneClass={ORDER_STATUS_STYLES[status]} />
}

export function PaymentStatusBadge({ status }: { status: PaymentStatus }) {
  return <StatusPill label={status} toneClass={PAYMENT_STATUS_STYLES[status]} />
}

export function RoleBadge({ role }: { role: UserRole }) {
  return <StatusPill label={role} toneClass={ROLE_STYLES[role]} />
}
