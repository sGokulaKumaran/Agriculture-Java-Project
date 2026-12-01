import { CheckCircle2 } from 'lucide-react'
import { Link } from 'react-router-dom'
import type { Order } from '../../types'
import { formatINR } from '../../utils/formatters'
import { OrderStatusBadge, PaymentStatusBadge } from '../StatusBadge'

export function OrderConfirmationView({ orders }: { orders: Order[] }) {
  return (
    <div className="mx-auto max-w-3xl px-4 py-12">
      <div className="rounded-3xl border border-emerald-200 bg-white p-8 shadow-sm">
        <div className="text-center">
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-emerald-100 text-emerald-700">
            <CheckCircle2 className="h-8 w-8" />
          </div>
          <h1 className="mt-4 text-2xl font-bold text-stone-900">
            {orders.length > 1 ? 'Your Farm Orders Are Confirmed!' : 'Order Confirmed!'}
          </h1>
          <p className="mt-1 text-sm text-stone-600">
            Checkout Batch:{' '}
            <span className="font-mono font-semibold text-stone-800">{orders[0]?.checkoutBatchId}</span>
          </p>
        </div>

        <div className="mt-6 space-y-3">
          {orders.map((order) => (
            <div key={order.id} className="rounded-2xl border border-stone-200 bg-stone-50 p-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <span className="font-mono text-sm font-bold text-stone-900">{order.orderNumber}</span>
                  <span className="ml-2 text-xs text-stone-500">from {order.farmName || order.farmerName}</span>
                </div>
                <div className="flex items-center gap-2">
                  <OrderStatusBadge status={order.status} />
                  <PaymentStatusBadge status={order.paymentStatus} />
                </div>
              </div>
              <div className="mt-2 flex items-center justify-between text-sm">
                <span className="text-stone-600">
                  {order.items.length} {order.items.length === 1 ? 'item' : 'items'} ({order.paymentMethod})
                </span>
                <span className="font-bold text-brand-800">{formatINR(order.totalAmount)}</span>
              </div>
            </div>
          ))}
        </div>

        <div className="mt-8 flex flex-wrap justify-center gap-3">
          <Link to="/orders" className="vh-btn-primary px-6">
            View Order History
          </Link>
          <Link
            to="/"
            className="rounded-xl border border-stone-200 px-6 py-2.5 text-sm font-semibold text-stone-700 hover:bg-stone-50"
          >
            Continue Shopping
          </Link>
        </div>
      </div>
    </div>
  )
}
