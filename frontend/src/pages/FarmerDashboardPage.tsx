import {
  AlertCircle,
  CheckCircle2,
  Edit3,
  Loader2,
  PackageCheck,
  Plus,
  Sprout,
  Trash2,
  TrendingUp,
  Truck,
} from 'lucide-react'
import { useEffect, useMemo, useState } from 'react'
import { catalogApi, extractErrorMessage, orderApi } from '../api'
import { ProductFormModal } from '../components/farmer/ProductFormModal'
import { ProductImage } from '../components/ProductImage'
import { OrderStatusBadge, PaymentStatusBadge } from '../components/StatusBadge'
import { useAuth } from '../context/useAuth'
import { useToast } from '../context/useToast'
import type { Category, Order, OrderStatus, Product } from '../types'
import { formatDateTime, formatINR, isProductInStock } from '../utils/formatters'

type FarmerTab = 'products' | 'orders'

export function FarmerDashboardPage() {
  const { user } = useAuth()
  const { showToast } = useToast()

  const [tab, setTab] = useState<FarmerTab>('products')
  const [products, setProducts] = useState<Product[]>([])
  const [orders, setOrders] = useState<Order[]>([])
  const [categories, setCategories] = useState<Category[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [modalOpen, setModalOpen] = useState(false)
  const [editingProduct, setEditingProduct] = useState<Product | null>(null)
  const [busyId, setBusyId] = useState<number | null>(null)

  useEffect(() => {
    let cancelled = false
    Promise.all([catalogApi.getFarmerProducts(), orderApi.getFarmerOrders(), catalogApi.getCategories()])
      .then(([prodList, orderList, catList]) => {
        if (!cancelled) {
          setProducts(prodList)
          setOrders(orderList)
          setCategories(catList)
        }
      })
      .catch((err) => {
        if (!cancelled) setError(extractErrorMessage(err, 'Failed to load farmer dashboard'))
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [])

  const stats = useMemo(() => {
    const activeListings = products.filter((p) => isProductInStock(p)).length
    const lowStock = products.filter((p) => p.availableQuantity <= 10).length
    const openOrders = orders.filter((o) => o.status === 'PLACED' || o.status === 'CONFIRMED' || o.status === 'SHIPPED').length
    const revenue = orders
      .filter((o) => o.status !== 'CANCELLED')
      .reduce((sum, o) => sum + o.totalAmount, 0)
    return { activeListings, lowStock, openOrders, revenue }
  }, [products, orders])

  const handleSavedProduct = (saved: Product, isEdit: boolean) => {
    setProducts((prev) =>
      isEdit ? prev.map((p) => (p.id === saved.id ? saved : p)) : [saved, ...prev],
    )
    setModalOpen(false)
    setEditingProduct(null)
    showToast(isEdit ? `Updated ${saved.name}` : `Published ${saved.name}`, 'success')
  }

  const handleDeleteProduct = async (product: Product) => {
    setBusyId(product.id)
    try {
      await catalogApi.deleteProduct(product.id)
      setProducts((prev) => prev.filter((p) => p.id !== product.id))
      showToast(`Deleted ${product.name}`, 'info')
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not delete product'), 'error')
    } finally {
      setBusyId(null)
    }
  }

  const handleStatusUpdate = async (order: Order, nextStatus: OrderStatus) => {
    setBusyId(order.id)
    try {
      const updated = await orderApi.updateFarmerOrderStatus(order.id, nextStatus)
      setOrders((prev) => prev.map((o) => (o.id === updated.id ? updated : o)))
      if (nextStatus === 'CANCELLED') {
        const refreshed = await catalogApi.getFarmerProducts()
        setProducts(refreshed)
      }
      showToast(`Order ${order.orderNumber} marked ${nextStatus}`, 'success')
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to update order status'), 'error')
    } finally {
      setBusyId(null)
    }
  }

  if (loading) {
    return (
      <div className="flex min-h-[55vh] items-center justify-center">
        <Loader2 className="h-6 w-6 animate-spin text-brand-700" />
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-stone-900">
            Farmer Studio {user?.farmName ? `— ${user.farmName}` : ''}
          </h1>
          <p className="mt-1 text-sm text-stone-600">Manage your produce listings and fulfill incoming customer orders</p>
        </div>

        <button
          type="button"
          onClick={() => {
            setEditingProduct(null)
            setModalOpen(true)
          }}
          className="vh-btn-primary px-5"
        >
          <Plus className="h-4 w-4" />
          Add Product
        </button>
      </div>

      {error && <div className="vh-alert-error mt-6">{error}</div>}

      {/* KPI Cards */}
      <section className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="rounded-2xl border border-stone-200 bg-white p-5 shadow-xs">
          <div className="flex items-center justify-between text-xs font-medium text-stone-500">
            <span>Active Listings</span>
            <Sprout className="h-4 w-4 text-brand-700" />
          </div>
          <p className="mt-2 text-2xl font-bold text-stone-900">{stats.activeListings}</p>
          <p className="mt-1 text-xs text-stone-500">of {products.length} total listings</p>
        </div>

        <div className="rounded-2xl border border-stone-200 bg-white p-5 shadow-xs">
          <div className="flex items-center justify-between text-xs font-medium text-stone-500">
            <span>Low Stock Alerts</span>
            <AlertCircle className="h-4 w-4 text-amber-600" />
          </div>
          <p className="mt-2 text-2xl font-bold text-amber-700">{stats.lowStock}</p>
          <p className="mt-1 text-xs text-stone-500">10 units or fewer left</p>
        </div>

        <div className="rounded-2xl border border-stone-200 bg-white p-5 shadow-xs">
          <div className="flex items-center justify-between text-xs font-medium text-stone-500">
            <span>Open Orders</span>
            <PackageCheck className="h-4 w-4 text-indigo-600" />
          </div>
          <p className="mt-2 text-2xl font-bold text-stone-900">{stats.openOrders}</p>
          <p className="mt-1 text-xs text-stone-500">{orders.length} total orders received</p>
        </div>

        <div className="rounded-2xl border border-stone-200 bg-white p-5 shadow-xs">
          <div className="flex items-center justify-between text-xs font-medium text-stone-500">
            <span>Farm Sales</span>
            <TrendingUp className="h-4 w-4 text-emerald-600" />
          </div>
          <p className="mt-2 text-2xl font-bold text-brand-800">{formatINR(stats.revenue)}</p>
          <p className="mt-1 text-xs text-stone-500">Excluding cancelled orders</p>
        </div>
      </section>

      {/* Tabs */}
      <div className="mt-8 flex gap-2 border-b border-stone-200">
        <button
          type="button"
          onClick={() => setTab('products')}
          className={`border-b-2 px-4 py-2.5 text-sm font-semibold transition ${
            tab === 'products'
              ? 'border-brand-800 text-brand-800'
              : 'border-transparent text-stone-500 hover:text-stone-800'
          }`}
        >
          My Products ({products.length})
        </button>
        <button
          type="button"
          onClick={() => setTab('orders')}
          className={`border-b-2 px-4 py-2.5 text-sm font-semibold transition ${
            tab === 'orders'
              ? 'border-brand-800 text-brand-800'
              : 'border-transparent text-stone-500 hover:text-stone-800'
          }`}
        >
          Orders Received ({orders.length})
        </button>
      </div>

      {/* Tab Content */}
      {tab === 'products' ? (
        products.length === 0 ? (
          <div className="mt-6 rounded-2xl border border-stone-200 bg-white p-12 text-center shadow-xs">
            <Sprout className="mx-auto h-10 w-10 text-stone-400" />
            <h2 className="mt-3 text-lg font-semibold text-stone-900">No products listed yet</h2>
            <p className="mt-1 text-sm text-stone-600">Publish your first harvest so customers can order directly from your farm.</p>
          </div>
        ) : (
          <div className="mt-6 grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {products.map((product) => {
              const inStock = isProductInStock(product)
              return (
                <article key={product.id} className="flex flex-col overflow-hidden rounded-2xl border border-stone-200 bg-white shadow-xs">
                  <div className="relative">
                    <ProductImage src={product.imageUrl} alt={product.name} className="h-44 w-full" />
                    <span className="absolute left-3 top-3 rounded-full bg-white/95 px-2.5 py-0.5 text-[11px] font-semibold text-stone-800">
                      {product.categoryName}
                    </span>
                    <span
                      className={`absolute right-3 top-3 rounded-full px-2.5 py-0.5 text-[11px] font-semibold ${
                        inStock ? 'bg-emerald-100 text-emerald-800' : 'bg-red-100 text-red-800'
                      }`}
                    >
                      {inStock ? `${product.availableQuantity} ${product.unit}` : 'Unavailable'}
                    </span>
                  </div>

                  <div className="flex flex-1 flex-col p-4">
                    <h3 className="text-base font-semibold text-stone-900">{product.name}</h3>
                    <p className="mt-1 text-sm font-bold text-brand-800">
                      {formatINR(product.price)} <span className="text-xs font-normal text-stone-500">/ {product.unit}</span>
                    </p>
                    {product.description && (
                      <p className="mt-2 line-clamp-2 text-xs text-stone-600">{product.description}</p>
                    )}

                    <div className="mt-auto flex gap-2 pt-4">
                      <button
                        type="button"
                        onClick={() => {
                          setEditingProduct(product)
                          setModalOpen(true)
                        }}
                        className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-stone-200 px-3 py-2 text-xs font-semibold text-stone-700 hover:bg-stone-50"
                      >
                        <Edit3 className="h-3.5 w-3.5" />
                        Edit
                      </button>
                      <button
                        type="button"
                        disabled={busyId === product.id}
                        onClick={() => void handleDeleteProduct(product)}
                        className="inline-flex items-center justify-center gap-1.5 rounded-xl border border-red-200 px-3 py-2 text-xs font-semibold text-red-700 hover:bg-red-50 disabled:opacity-60"
                      >
                        {busyId === product.id ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <Trash2 className="h-3.5 w-3.5" />}
                        Delete
                      </button>
                    </div>
                  </div>
                </article>
              )
            })}
          </div>
        )
      ) : orders.length === 0 ? (
        <div className="mt-6 rounded-2xl border border-stone-200 bg-white p-12 text-center shadow-xs">
          <PackageCheck className="mx-auto h-10 w-10 text-stone-400" />
          <h2 className="mt-3 text-lg font-semibold text-stone-900">No orders received yet</h2>
          <p className="mt-1 text-sm text-stone-600">When customers order your produce, fulfillment actions will appear here.</p>
        </div>
      ) : (
        <div className="mt-6 space-y-4">
          {orders.map((order) => (
            <article key={order.id} className="rounded-2xl border border-stone-200 bg-white p-5 shadow-xs">
              <div className="flex flex-wrap items-start justify-between gap-4 border-b border-stone-100 pb-4">
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="font-mono text-sm font-bold text-stone-900">{order.orderNumber}</span>
                    <OrderStatusBadge status={order.status} />
                    <PaymentStatusBadge status={order.paymentStatus} />
                  </div>
                  <p className="mt-1 text-xs text-stone-500">
                    {formatDateTime(order.createdAt)} · Customer: <strong className="text-stone-800">{order.customerName}</strong> ({order.contactPhone})
                  </p>
                  <p className="mt-0.5 text-xs text-stone-500">Ship to: {order.shippingAddress}</p>
                </div>

                <div className="text-right">
                  <p className="text-lg font-bold text-brand-800">{formatINR(order.totalAmount)}</p>
                  <p className="text-xs text-stone-500">{order.paymentMethod}</p>
                </div>
              </div>

              <ul className="mt-3 divide-y divide-stone-100 rounded-xl bg-stone-50 px-4">
                {order.items.map((item) => (
                  <li key={item.id} className="flex justify-between py-2 text-sm">
                    <span className="text-stone-800">
                      {item.productName} ({item.quantity} {item.unit})
                    </span>
                    <span className="font-semibold text-stone-900">{formatINR(item.lineTotal)}</span>
                  </li>
                ))}
              </ul>

              <div className="mt-4 flex flex-wrap justify-end gap-2">
                {order.status === 'PLACED' && (
                  <>
                    <button
                      type="button"
                      disabled={busyId === order.id}
                      onClick={() => void handleStatusUpdate(order, 'CONFIRMED')}
                      className="vh-btn-primary px-4 py-2 text-xs"
                    >
                      <CheckCircle2 className="h-3.5 w-3.5" />
                      Confirm Order
                    </button>
                    <button
                      type="button"
                      disabled={busyId === order.id}
                      onClick={() => void handleStatusUpdate(order, 'CANCELLED')}
                      className="rounded-xl border border-red-200 px-3.5 py-2 text-xs font-semibold text-red-700 hover:bg-red-50 disabled:opacity-60"
                    >
                      Cancel Order
                    </button>
                  </>
                )}

                {order.status === 'CONFIRMED' && (
                  <>
                    <button
                      type="button"
                      disabled={busyId === order.id}
                      onClick={() => void handleStatusUpdate(order, 'SHIPPED')}
                      className="vh-btn-primary px-4 py-2 text-xs"
                    >
                      <Truck className="h-3.5 w-3.5" />
                      Mark Shipped
                    </button>
                    <button
                      type="button"
                      disabled={busyId === order.id}
                      onClick={() => void handleStatusUpdate(order, 'CANCELLED')}
                      className="rounded-xl border border-red-200 px-3.5 py-2 text-xs font-semibold text-red-700 hover:bg-red-50 disabled:opacity-60"
                    >
                      Cancel Order
                    </button>
                  </>
                )}

                {order.status === 'SHIPPED' && (
                  <button
                    type="button"
                    disabled={busyId === order.id}
                    onClick={() => void handleStatusUpdate(order, 'DELIVERED')}
                    className="vh-btn-primary px-4 py-2 text-xs"
                  >
                    <CheckCircle2 className="h-3.5 w-3.5" />
                    Mark Delivered
                  </button>
                )}
              </div>
            </article>
          ))}
        </div>
      )}

      <ProductFormModal
        open={modalOpen}
        product={editingProduct}
        categories={categories}
        onClose={() => {
          setModalOpen(false)
          setEditingProduct(null)
        }}
        onSaved={handleSavedProduct}
      />
    </div>
  )
}
