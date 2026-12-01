import {
  AlertTriangle,
  Banknote,
  CreditCard,
  Info,
  Loader2,
  ShieldCheck,
  Smartphone,
  Split,
} from 'lucide-react'
import { useMemo, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { extractErrorMessage, orderApi } from '../api'
import { OrderConfirmationView } from '../components/checkout/OrderConfirmationView'
import { SimulatedPaymentModal } from '../components/checkout/SimulatedPaymentModal'
import { useAuth } from '../context/useAuth'
import { useCart } from '../context/useCart'
import { useToast } from '../context/useToast'
import type { CartItem, Order, PaymentMethod } from '../types'
import { formatINR } from '../utils/formatters'

interface FarmerGroup {
  farmerId: number
  farmerLabel: string
  items: CartItem[]
}

export function CheckoutPage() {
  const { user } = useAuth()
  const { cart, loading: cartLoading, refreshCart } = useCart()
  const { showToast } = useToast()

  const [shippingAddress, setShippingAddress] = useState(user?.address || '')
  const [contactPhone, setContactPhone] = useState(user?.phone || '')
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('COD')
  const [onlineMode, setOnlineMode] = useState<'UPI' | 'CARD'>('UPI')
  const [upiId, setUpiId] = useState('customer@okaxis')
  const [cardNumber, setCardNumber] = useState('4532 •••• •••• 1094')
  const [cardExpiry, setCardExpiry] = useState('08/29')
  const [cardCvv, setCardCvv] = useState('123')
  const [showSimModal, setShowSimModal] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [placedOrders, setPlacedOrders] = useState<Order[] | null>(null)

  const hasInvalidItems = cart.items.some(
    (item) => !item.available || item.availableQuantity <= 0 || item.quantity > item.availableQuantity,
  )

  const farmerGroups = useMemo<FarmerGroup[]>(() => {
    const groups = new Map<number, FarmerGroup>()
    for (const item of cart.items) {
      const existing = groups.get(item.farmerId)
      if (existing) {
        existing.items.push(item)
      } else {
        groups.set(item.farmerId, {
          farmerId: item.farmerId,
          farmerLabel: item.farmName || item.farmerName,
          items: [item],
        })
      }
    }
    return Array.from(groups.values())
  }, [cart.items])

  const submitOrder = async () => {
    setError(null)
    setSubmitting(true)
    try {
      const orders = await orderApi.checkout({
        paymentMethod,
        shippingAddress: shippingAddress.trim(),
        contactPhone: contactPhone.trim(),
      })
      setPlacedOrders(orders)
      setShowSimModal(false)
      await refreshCart()
      showToast(
        orders.length > 1 ? `${orders.length} farm orders placed successfully!` : 'Order placed successfully!',
        'success',
      )
    } catch (err) {
      setShowSimModal(false)
      setError(extractErrorMessage(err, 'Checkout failed'))
    } finally {
      setSubmitting(false)
    }
  }

  const handleCheckoutFormSubmit = (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    if (hasInvalidItems) {
      setError('Please update or remove unavailable items in your cart before placing an order.')
      return
    }
    if (!shippingAddress.trim() || !contactPhone.trim()) {
      setError('Please enter both delivery address and contact phone.')
      return
    }
    if (paymentMethod === 'ONLINE_SIMULATED') {
      if (onlineMode === 'UPI' && !upiId.includes('@')) {
        setError('Please enter a valid simulated UPI ID (e.g. name@upi).')
        return
      }
      if (onlineMode === 'CARD' && (!cardNumber.trim() || !cardExpiry.trim() || cardCvv.trim().length < 3)) {
        setError('Please complete the simulated test card details.')
        return
      }
      setShowSimModal(true)
      return
    }
    void submitOrder()
  }

  if (placedOrders) {
    return <OrderConfirmationView orders={placedOrders} />
  }

  if (cartLoading) {
    return (
      <div className="flex min-h-[50vh] items-center justify-center">
        <Loader2 className="h-6 w-6 animate-spin text-brand-700" />
      </div>
    )
  }

  if (cart.items.length === 0) {
    return (
      <div className="mx-auto max-w-xl px-4 py-16 text-center">
        <div className="rounded-2xl border border-stone-200 bg-white p-10 shadow-xs">
          <h1 className="text-xl font-bold text-stone-900">Your cart is empty</h1>
          <p className="mt-2 text-sm text-stone-600">Add fresh produce before checking out.</p>
          <Link to="/" className="vh-btn-primary mt-5 px-6">
            Return to Marketplace
          </Link>
        </div>
      </div>
    )
  }

  const paymentSummary = onlineMode === 'UPI' ? `UPI (${upiId})` : `Card (${cardNumber})`

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:px-8">
      <h1 className="text-2xl font-bold text-stone-900">Checkout</h1>
      <p className="mt-1 text-sm text-stone-600">Confirm delivery details and choose Cash on Delivery or Simulated Online Payment</p>

      {hasInvalidItems && (
        <div className="mt-4 flex flex-wrap items-center justify-between gap-2 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900">
          <span className="flex items-center gap-2">
            <AlertTriangle className="h-4 w-4 shrink-0 text-amber-700" />
            Some cart items are out of stock or exceed available quantity.
          </span>
          <Link to="/cart" className="font-semibold underline">
            Review Cart
          </Link>
        </div>
      )}

      {error && <div className="vh-alert-error mt-4">{error}</div>}

      <form onSubmit={handleCheckoutFormSubmit} className="mt-6 grid gap-8 lg:grid-cols-3">
        <div className="space-y-6 lg:col-span-2">
          <section className="rounded-2xl border border-stone-200 bg-white p-6 shadow-xs">
            <h2 className="text-lg font-bold text-stone-900">1. Delivery Information</h2>
            <div className="mt-4 space-y-4">
              <div>
                <label htmlFor="chk-phone" className="mb-1 block text-sm font-medium text-stone-700">
                  Contact Phone *
                </label>
                <input
                  id="chk-phone"
                  type="tel"
                  required
                  value={contactPhone}
                  onChange={(e) => setContactPhone(e.target.value)}
                  placeholder="9876543210"
                  className="vh-input"
                />
              </div>
              <div>
                <label htmlFor="chk-addr" className="mb-1 block text-sm font-medium text-stone-700">
                  Delivery Address *
                </label>
                <textarea
                  id="chk-addr"
                  rows={3}
                  required
                  value={shippingAddress}
                  onChange={(e) => setShippingAddress(e.target.value)}
                  placeholder="House/Flat no, Street, City, Pincode"
                  className="vh-input"
                />
              </div>
            </div>
          </section>

          <section className="rounded-2xl border border-stone-200 bg-white p-6 shadow-xs">
            <h2 className="text-lg font-bold text-stone-900">2. Payment Method</h2>
            <div className="mt-4 grid gap-3 sm:grid-cols-2">
              <button
                type="button"
                onClick={() => setPaymentMethod('COD')}
                className={`flex items-start gap-3 rounded-xl border p-4 text-left transition ${
                  paymentMethod === 'COD'
                    ? 'border-brand-700 bg-brand-50 ring-2 ring-brand-100'
                    : 'border-stone-200 hover:bg-stone-50'
                }`}
              >
                <Banknote className="mt-0.5 h-5 w-5 shrink-0 text-brand-800" />
                <div>
                  <span className="block text-sm font-semibold text-stone-900">Cash on Delivery</span>
                  <span className="mt-0.5 block text-xs text-stone-600">Pay cash when produce arrives at your door</span>
                </div>
              </button>

              <button
                type="button"
                onClick={() => setPaymentMethod('ONLINE_SIMULATED')}
                className={`flex items-start gap-3 rounded-xl border p-4 text-left transition ${
                  paymentMethod === 'ONLINE_SIMULATED'
                    ? 'border-brand-700 bg-brand-50 ring-2 ring-brand-100'
                    : 'border-stone-200 hover:bg-stone-50'
                }`}
              >
                <CreditCard className="mt-0.5 h-5 w-5 shrink-0 text-brand-800" />
                <div>
                  <span className="block text-sm font-semibold text-stone-900">Simulated Online Payment</span>
                  <span className="mt-0.5 block text-xs text-stone-600">Demo UPI or test card instant confirmation</span>
                </div>
              </button>
            </div>

            {paymentMethod === 'ONLINE_SIMULATED' && (
              <div className="mt-4 rounded-xl border border-stone-200 bg-stone-50 p-4">
                <div className="flex gap-2">
                  <button
                    type="button"
                    onClick={() => setOnlineMode('UPI')}
                    className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold ${
                      onlineMode === 'UPI' ? 'bg-brand-800 text-white' : 'border border-stone-200 bg-white text-stone-700'
                    }`}
                  >
                    <Smartphone className="h-3.5 w-3.5" />
                    UPI
                  </button>
                  <button
                    type="button"
                    onClick={() => setOnlineMode('CARD')}
                    className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold ${
                      onlineMode === 'CARD' ? 'bg-brand-800 text-white' : 'border border-stone-200 bg-white text-stone-700'
                    }`}
                  >
                    <CreditCard className="h-3.5 w-3.5" />
                    Test Card
                  </button>
                </div>

                {onlineMode === 'UPI' ? (
                  <div className="mt-3">
                    <label htmlFor="sim-upi" className="mb-1 block text-xs font-medium text-stone-700">
                      Simulated UPI ID
                    </label>
                    <input
                      id="sim-upi"
                      type="text"
                      value={upiId}
                      onChange={(e) => setUpiId(e.target.value)}
                      className="vh-input bg-white"
                    />
                  </div>
                ) : (
                  <div className="mt-3 grid gap-3 sm:grid-cols-3">
                    <div className="sm:col-span-3">
                      <label htmlFor="sim-card" className="mb-1 block text-xs font-medium text-stone-700">
                        Test Card Number
                      </label>
                      <input
                        id="sim-card"
                        type="text"
                        value={cardNumber}
                        onChange={(e) => setCardNumber(e.target.value)}
                        className="vh-input bg-white"
                      />
                    </div>
                    <div className="sm:col-span-2">
                      <label htmlFor="sim-exp" className="mb-1 block text-xs font-medium text-stone-700">
                        Expiry (MM/YY)
                      </label>
                      <input
                        id="sim-exp"
                        type="text"
                        value={cardExpiry}
                        onChange={(e) => setCardExpiry(e.target.value)}
                        className="vh-input bg-white"
                      />
                    </div>
                    <div>
                      <label htmlFor="sim-cvv" className="mb-1 block text-xs font-medium text-stone-700">
                        CVV
                      </label>
                      <input
                        id="sim-cvv"
                        type="password"
                        maxLength={4}
                        value={cardCvv}
                        onChange={(e) => setCardCvv(e.target.value)}
                        className="vh-input bg-white"
                      />
                    </div>
                  </div>
                )}

                <p className="mt-2.5 flex items-center gap-1.5 text-[11px] text-stone-500">
                  <Info className="h-3.5 w-3.5 text-brand-700" />
                  Academic simulation only — no real money is charged.
                </p>
              </div>
            )}
          </section>
        </div>

        <aside className="h-fit rounded-2xl border border-stone-200 bg-white p-6 shadow-xs">
          <h2 className="text-lg font-bold text-stone-900">Order Review</h2>

          {farmerGroups.length > 1 && (
            <div className="mt-3 flex items-start gap-2 rounded-xl border border-amber-200 bg-amber-50 p-3 text-xs text-amber-900">
              <Split className="mt-0.5 h-4 w-4 shrink-0 text-amber-700" />
              <span>
                Items come from <strong>{farmerGroups.length} farms</strong> and will automatically split into {farmerGroups.length} coordinated orders so each farmer fulfills independently.
              </span>
            </div>
          )}

          <div className="mt-4 space-y-4 border-b border-stone-200 pb-4">
            {farmerGroups.map((group) => (
              <div key={group.farmerId} className="rounded-xl bg-stone-50 p-3">
                <p className="text-xs font-semibold text-brand-800">{group.farmerLabel}</p>
                <ul className="mt-2 space-y-1.5 text-xs text-stone-700">
                  {group.items.map((item) => (
                    <li key={item.itemId} className="flex justify-between gap-2">
                      <span className="truncate">
                        {item.productName} ({item.quantity} {item.unit})
                      </span>
                      <span className="shrink-0 font-medium">{formatINR(item.subtotal)}</span>
                    </li>
                  ))}
                </ul>
              </div>
            ))}
          </div>

          <div className="mt-4 flex items-center justify-between">
            <span className="text-base font-semibold text-stone-900">Payable Total</span>
            <span className="text-xl font-bold text-brand-800">{formatINR(cart.totalAmount)}</span>
          </div>

          <button type="submit" disabled={submitting || hasInvalidItems} className="vh-btn-primary mt-6 w-full py-3">
            {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <ShieldCheck className="h-4 w-4" />}
            {paymentMethod === 'ONLINE_SIMULATED' ? 'Review & Simulate Payment' : 'Place Order (COD)'}
          </button>
        </aside>
      </form>

      <SimulatedPaymentModal
        open={showSimModal}
        submitting={submitting}
        methodSummary={paymentSummary}
        amount={cart.totalAmount}
        onCancel={() => setShowSimModal(false)}
        onConfirm={() => void submitOrder()}
      />
    </div>
  )
}
