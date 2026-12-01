import { CheckCircle2, Loader2, Package, Phone, MapPin, XCircle } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { extractErrorMessage, orderApi } from '../api'
import { OrderStatusBadge, PaymentStatusBadge } from '../components/StatusBadge'
import { useToast } from '../context/useToast'
import type { Order, OrderStatus } from '../types'
import { formatDateTime, formatINR } from '../utils/formatters'

const STATUS_STEPS: OrderStatus[] = ['PLACED', 'CONFIRMED', 'SHIPPED', 'DELIVERED']

export function CustomerOrdersPage() {
  const { showToast } = useToast()
  const [orders, setOrders] = useState<Order[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [cancellingId, setCancellingId] = useState<number | null>(null)

  useEffect(() => {
    let cancelled = false
    orderApi
      .getMyOrders()
      .then((list) => {
        if (!cancelled) setOrders(list)
      })
      .catch((err) => {
        if (!cancelled) setError(extractErrorMessage(err, 'Failed to load orders'))
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [])

  const handleCancel = async (order: Order) => {
    setCancellingId(order.id)
    try {
      const updated = await orderApi.cancelOrder(order.id)
      setOrders((prev) => prev.map((o) => (o.id === updated.id ? updated : o)))
      showToast(`Order ${order.orderNumber} cancelled and stock restored`, 'info')
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not cancel order'), 'error')
    } finally {
      setCancellingId(null)
    }
  }

  if (loading) {
    return (
      <div className="flex min-h-[50vh] items-center justify-center">
        <Loader2 className="h-6 w-6 animate-spin text-brand-700" />
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-5xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-stone-900">My Orders</h1>
          <p className="mt-1 text-sm text-stone-600">Track farm fulfillment status and payment details</p>
        </div>
        <Link to="/" className="rounded-xl border border-stone-200 bg-white px-4 py-2 text-sm font-medium text-stone-700 hover:bg-stone-50">
          Shop More Produce
        </Link>
      </div>

      {error && <div className="vh-alert-error mt-6">{error}</div>}

      {orders.length === 0 && !error ? (
        <div className="mt-8 rounded-3xl border border-stone-200 bg-white p-12 text-center shadow-xs">
          <Package className="mx-auto h-10 w-10 text-stone-400" />
          <h2 className="mt-3 text-lg font-semibold text-stone-900">No orders placed yet</h2>
          <p className="mt-1 text-sm text-stone-600">Once you check out from your cart, your orders will appear here.</p>
          <Link to="/" className="vh-btn-primary mt-6 px-6">
            Explore Marketplace
          </Link>
        </div>
      ) : (
        <div className="mt-6 space-y-5">
          {orders.map((order) => {
            const currentStepIdx = STATUS_STEPS.indexOf(order.status)
            return (
              <article key={order.id} className="rounded-2xl border border-stone-200 bg-white p-6 shadow-xs">
                <div className="flex flex-wrap items-start justify-between gap-4 border-b border-stone-100 pb-4">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-mono text-sm font-bold text-stone-900">{order.orderNumber}</span>
                      <OrderStatusBadge status={order.status} />
                      <PaymentStatusBadge status={order.paymentStatus} />
                    </div>
                    <p className="mt-1 text-xs text-stone-500">
                      Placed on {formatDateTime(order.createdAt)} · Farm:{' '}
                      <span className="font-semibold text-stone-700">{order.farmName || order.farmerName}</span>
                    </p>
                  </div>

                  <div className="text-right">
                    <p className="text-lg font-bold text-brand-800">{formatINR(order.totalAmount)}</p>
                    <p className="text-xs text-stone-500">
                      {order.paymentMethod === 'ONLINE_SIMULATED' ? 'Online Simulated' : 'Cash on Delivery'}
                    </p>
                  </div>
                </div>

                {/* Status Progression */}
                {order.status === 'CANCELLED' ? (
                  <div className="mt-4 flex items-center gap-2 rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-800">
                    <XCircle className="h-4 w-4 shrink-0" />
                    This order was cancelled and item quantities were returned to farm stock.
                  </div>
                ) : (
                  <div className="mt-4 grid grid-cols-4 gap-2">
                    {STATUS_STEPS.map((step, index) => {
                      const reached = index <= currentStepIdx
                      return (
                        <div key={step} className="flex flex-col gap-1">
                          <div className={`h-1.5 rounded-full ${reached ? 'bg-brand-700' : 'bg-stone-200'}`} />
                          <span
                            className={`flex items-center gap-1 text-[11px] font-semibold ${
                              reached ? 'text-brand-800' : 'text-stone-400'
                            }`}
                          >
                            {reached && <CheckCircle2 className="h-3 w-3 shrink-0" />}
                            {step}
                          </span>
                        </div>
                      )
                    })}
                  </div>
                )}

                {/* Items */}
                <ul className="mt-4 divide-y divide-stone-100 rounded-xl border border-stone-100 bg-stone-50/70 px-4">
                  {order.items.map((item) => (
                    <li key={item.id} className="flex flex-wrap items-center justify-between gap-2 py-2.5 text-sm">
                      <div>
                        <span className="font-medium text-stone-900">{item.productName}</span>
                        <span className="ml-2 text-xs text-stone-500">
                          {item.quantity} {item.unit} × {formatINR(item.unitPrice)}
                        </span>
                      </div>
                      <span className="font-semibold text-stone-900">{formatINR(item.lineTotal)}</span>
                    </li>
                  ))}
                </ul>

                <div className="mt-4 flex flex-wrap items-center justify-between gap-3 pt-1 text-xs text-stone-600">
                  <div className="flex flex-wrap items-center gap-4">
                    <span className="inline-flex items-center gap-1">
                      <MapPin className="h-3.5 w-3.5 text-stone-400" />
                      {order.shippingAddress}
                    </span>
                    <span className="inline-flex items-center gap-1">
                      <Phone className="h-3.5 w-3.5 text-stone-400" />
                      {order.contactPhone}
                    </span>
                  </div>

                  {order.status === 'PLACED' && (
                    <button
                      type="button"
                      disabled={cancellingId === order.id}
                      onClick={() => void handleCancel(order)}
                      className="inline-flex items-center gap-1.5 rounded-xl border border-red-200 bg-white px-3 py-1.5 text-xs font-semibold text-red-700 transition hover:bg-red-50 disabled:opacity-60"
                    >
                      {cancellingId === order.id && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                      Cancel Order
                    </button>
                  )}
                </div>
              </article>
            )
          })}
        </div>
      )}
    </div>
  )
}
