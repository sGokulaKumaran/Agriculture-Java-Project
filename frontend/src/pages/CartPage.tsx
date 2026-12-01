import { AlertTriangle, ArrowRight, Loader2, Minus, Plus, ShoppingCart, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { extractErrorMessage } from '../api'
import { ProductImage } from '../components/ProductImage'
import { useCart } from '../context/useCart'
import { useToast } from '../context/useToast'
import { formatINR } from '../utils/formatters'

export function CartPage() {
  const { cart, loading, updateQuantity, removeItem, clearCart } = useCart()
  const { showToast } = useToast()
  const navigate = useNavigate()
  const [busyItemId, setBusyItemId] = useState<number | null>(null)
  const [clearing, setClearing] = useState(false)

  const hasInvalidItems = cart.items.some(
    (item) => !item.available || item.availableQuantity <= 0 || item.quantity > item.availableQuantity,
  )

  const handleQuantityChange = async (itemId: number, nextQty: number) => {
    setBusyItemId(itemId)
    try {
      await updateQuantity(itemId, nextQty)
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not update quantity'), 'error')
    } finally {
      setBusyItemId(null)
    }
  }

  const handleRemove = async (itemId: number, name: string) => {
    setBusyItemId(itemId)
    try {
      await removeItem(itemId)
      showToast(`Removed ${name} from cart`, 'info')
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not remove item'), 'error')
    } finally {
      setBusyItemId(null)
    }
  }

  const handleClear = async () => {
    setClearing(true)
    try {
      await clearCart()
      showToast('Cart cleared', 'info')
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not clear cart'), 'error')
    } finally {
      setClearing(false)
    }
  }

  if (loading) {
    return (
      <div className="flex min-h-[50vh] items-center justify-center">
        <Loader2 className="h-6 w-6 animate-spin text-brand-700" />
      </div>
    )
  }

  if (cart.items.length === 0) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-16 text-center">
        <div className="rounded-3xl border border-stone-200 bg-white p-12 shadow-xs">
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-brand-50 text-brand-700">
            <ShoppingCart className="h-7 w-7" />
          </div>
          <h1 className="mt-4 text-2xl font-bold text-stone-900">Your cart is empty</h1>
          <p className="mt-2 text-sm text-stone-600">
            Explore farm-fresh vegetables, fruits, grains, and spices directly from local growers.
          </p>
          <Link to="/" className="vh-btn-primary mt-6 px-6">
            Browse Marketplace
          </Link>
        </div>
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-stone-900">Shopping Cart</h1>
          <p className="mt-1 text-sm text-stone-600">
            {cart.totalItems} {cart.totalItems === 1 ? 'item' : 'items'} ready for checkout
          </p>
        </div>
        <button
          type="button"
          disabled={clearing}
          onClick={() => void handleClear()}
          className="inline-flex items-center gap-1.5 rounded-xl border border-red-200 bg-white px-3.5 py-2 text-xs font-semibold text-red-700 transition hover:bg-red-50 disabled:opacity-60"
        >
          <Trash2 className="h-3.5 w-3.5" />
          Clear Cart
        </button>
      </div>

      {hasInvalidItems && (
        <div className="mt-4 flex items-center gap-2 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900">
          <AlertTriangle className="h-4 w-4 shrink-0 text-amber-700" />
          <span>Some items in your cart are out of stock or exceed current farm stock. Adjust or remove them to proceed.</span>
        </div>
      )}

      <div className="mt-6 grid gap-8 lg:grid-cols-3">
        <div className="space-y-4 lg:col-span-2">
          {cart.items.map((item) => {
            const busy = busyItemId === item.itemId
            const outOfStock = !item.available || item.availableQuantity <= 0
            const exceedsStock = !outOfStock && item.quantity > item.availableQuantity

            return (
              <div
                key={item.itemId}
                className={`flex flex-col gap-4 rounded-2xl border bg-white p-4 shadow-xs sm:flex-row sm:items-center ${
                  outOfStock || exceedsStock ? 'border-amber-300' : 'border-stone-200'
                }`}
              >
                <Link to={`/products/${item.productId}`} className="shrink-0 overflow-hidden rounded-xl">
                  <ProductImage src={item.imageUrl} alt={item.productName} className="h-24 w-full sm:w-28" />
                </Link>

                <div className="flex-1">
                  <Link to={`/products/${item.productId}`} className="text-base font-semibold text-stone-900 hover:text-brand-800">
                    {item.productName}
                  </Link>
                  <p className="mt-0.5 text-xs text-stone-500">Sold by {item.farmName || item.farmerName}</p>
                  <p className="mt-1 text-sm font-medium text-brand-800">
                    {formatINR(item.unitPrice)} <span className="text-xs font-normal text-stone-500">/ {item.unit}</span>
                  </p>
                  {outOfStock ? (
                    <p className="mt-1 text-xs font-semibold text-red-700">Currently out of stock — please remove item</p>
                  ) : exceedsStock ? (
                    <p className="mt-1 text-xs font-semibold text-amber-800">
                      Only {item.availableQuantity} {item.unit} left — reduce quantity to continue
                    </p>
                  ) : (
                    <p className="mt-0.5 text-[11px] text-stone-500">
                      Available stock: {item.availableQuantity} {item.unit}
                    </p>
                  )}
                </div>

                <div className="flex items-center justify-between gap-4 sm:flex-col sm:items-end">
                  <div className="inline-flex items-center rounded-xl border border-stone-200 bg-stone-50">
                    <button
                      type="button"
                      disabled={busy || item.quantity <= 1}
                      onClick={() => void handleQuantityChange(item.itemId, item.quantity - 1)}
                      className="p-2 text-stone-600 hover:text-stone-900 disabled:opacity-40"
                      aria-label="Decrease quantity"
                    >
                      <Minus className="h-3.5 w-3.5" />
                    </button>
                    <span className="min-w-[2rem] text-center text-sm font-semibold text-stone-900">
                      {busy ? <Loader2 className="mx-auto h-3.5 w-3.5 animate-spin" /> : item.quantity}
                    </span>
                    <button
                      type="button"
                      disabled={busy || outOfStock || item.quantity >= item.availableQuantity}
                      onClick={() => void handleQuantityChange(item.itemId, item.quantity + 1)}
                      className="p-2 text-stone-600 hover:text-stone-900 disabled:opacity-40"
                      aria-label="Increase quantity"
                    >
                      <Plus className="h-3.5 w-3.5" />
                    </button>
                  </div>

                  <div className="flex items-center gap-3">
                    <span className="text-base font-bold text-stone-900">{formatINR(item.subtotal)}</span>
                    <button
                      type="button"
                      disabled={busy}
                      onClick={() => void handleRemove(item.itemId, item.productName)}
                      className="rounded-lg p-1.5 text-stone-400 hover:bg-red-50 hover:text-red-600"
                      aria-label={`Remove ${item.productName}`}
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              </div>
            )
          })}
        </div>

        <aside className="h-fit rounded-2xl border border-stone-200 bg-white p-6 shadow-xs">
          <h2 className="text-lg font-bold text-stone-900">Order Summary</h2>
          <dl className="mt-4 space-y-3 border-b border-stone-200 pb-4 text-sm">
            <div className="flex justify-between text-stone-600">
              <dt>Items ({cart.totalItems})</dt>
              <dd className="font-medium text-stone-900">{formatINR(cart.totalAmount)}</dd>
            </div>
            <div className="flex justify-between text-stone-600">
              <dt>Farm Delivery</dt>
              <dd className="font-medium text-emerald-700">Free</dd>
            </div>
          </dl>
          <div className="mt-4 flex items-center justify-between">
            <span className="text-base font-semibold text-stone-900">Total</span>
            <span className="text-xl font-bold text-brand-800">{formatINR(cart.totalAmount)}</span>
          </div>

          <button
            type="button"
            disabled={hasInvalidItems}
            onClick={() => navigate('/checkout')}
            className="vh-btn-primary mt-6 w-full py-3"
          >
            Proceed to Checkout
            <ArrowRight className="h-4 w-4" />
          </button>
          <Link to="/" className="mt-3 block text-center text-xs font-medium text-stone-600 hover:text-brand-800">
            Continue browsing produce
          </Link>
        </aside>
      </div>
    </div>
  )
}
