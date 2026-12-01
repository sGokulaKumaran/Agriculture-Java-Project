import {
  IndianRupee,
  Loader2,
  Package,
  ShoppingBag,
  Trash2,
  Users,
} from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { adminApi, catalogApi, extractErrorMessage } from '../api'
import { AdminCategoriesTab } from '../components/admin/AdminCategoriesTab'
import { OrderItemsList } from '../components/OrderItemsList'
import { ProductImage } from '../components/ProductImage'
import { OrderStatusBadge, PaymentStatusBadge, RoleBadge } from '../components/StatusBadge'
import { useToast } from '../context/useToast'
import type { AdminStats, Category, Order, OrderStatus, Product, User } from '../types'
import { formatDateTime, formatINR } from '../utils/formatters'
import { ORDER_NEXT_STATUSES } from '../utils/orderTransitions'

type AdminTab = 'users' | 'categories' | 'products' | 'orders'
type AdminBusyTarget = { kind: 'user' | 'product' | 'delete-product' | 'order'; id: number } | null

export function AdminDashboardPage() {
  const { showToast } = useToast()

  const [tab, setTab] = useState<AdminTab>('users')
  const [stats, setStats] = useState<AdminStats | null>(null)
  const [users, setUsers] = useState<User[]>([])
  const [categories, setCategories] = useState<Category[]>([])
  const [products, setProducts] = useState<Product[]>([])
  const [orders, setOrders] = useState<Order[]>([])
  const [orderFilter, setOrderFilter] = useState<OrderStatus | 'ALL'>('ALL')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [busyTarget, setBusyTarget] = useState<AdminBusyTarget>(null)

  const refreshStats = useCallback(async () => {
    try {
      const nextStats = await adminApi.getStats()
      setStats(nextStats)
    } catch {
      /* ignore silent stat refresh failure */
    }
  }, [])

  useEffect(() => {
    let cancelled = false
    Promise.all([
      adminApi.getStats(),
      adminApi.getUsers(),
      catalogApi.getCategories(),
      adminApi.getProducts(),
      adminApi.getOrders(),
    ])
      .then(([statsData, userList, catList, prodList, orderList]) => {
        if (!cancelled) {
          setStats(statsData)
          setUsers(userList)
          setCategories(catList)
          setProducts(prodList)
          setOrders(orderList)
        }
      })
      .catch((err) => {
        if (!cancelled) setError(extractErrorMessage(err, 'Failed to load admin dashboard'))
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [])

  const handleToggleUser = async (targetUser: User) => {
    setBusyTarget({ kind: 'user', id: targetUser.id })
    try {
      const updated = await adminApi.updateUserStatus(targetUser.id, !targetUser.active)
      setUsers((prev) => prev.map((u) => (u.id === updated.id ? updated : u)))
      showToast(`${updated.name} is now ${updated.active ? 'active' : 'disabled'}`, 'success')
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not update user status'), 'error')
    } finally {
      setBusyTarget(null)
    }
  }

  const handleToggleProduct = async (product: Product) => {
    setBusyTarget({ kind: 'product', id: product.id })
    try {
      const updated = await adminApi.updateProductAvailability(product.id, !product.available)
      setProducts((prev) => prev.map((p) => (p.id === updated.id ? updated : p)))
      showToast(`${updated.name} marked ${updated.available ? 'available' : 'hidden'}`, 'success')
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not update product availability'), 'error')
    } finally {
      setBusyTarget(null)
    }
  }

  const handleDeleteProduct = async (product: Product) => {
    if (!window.confirm(`Delete product "${product.name}"?`)) {
      return
    }
    setBusyTarget({ kind: 'delete-product', id: product.id })
    try {
      await adminApi.deleteProduct(product.id)
      setProducts((prev) => prev.filter((p) => p.id !== product.id))
      await refreshStats()
      showToast(`Deleted ${product.name}`, 'info')
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not delete product'), 'error')
    } finally {
      setBusyTarget(null)
    }
  }

  const handleOrderStatus = async (order: Order, nextStatus: OrderStatus) => {
    setBusyTarget({ kind: 'order', id: order.id })
    try {
      const updated = await adminApi.updateOrderStatus(order.id, nextStatus)
      setOrders((prev) => prev.map((o) => (o.id === updated.id ? updated : o)))
      showToast(`Order ${order.orderNumber} updated to ${nextStatus}`, 'success')
      try {
        await refreshStats()
        if (nextStatus === 'CANCELLED') {
          setProducts(await adminApi.getProducts())
        }
      } catch {
        // Non-fatal: order status was updated on the server
      }
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not update order status'), 'error')
    } finally {
      setBusyTarget(null)
    }
  }

  if (loading) {
    return (
      <div className="flex min-h-[55vh] items-center justify-center">
        <Loader2 className="h-6 w-6 animate-spin text-brand-700" />
      </div>
    )
  }

  const filteredOrders = orderFilter === 'ALL' ? orders : orders.filter((o) => o.status === orderFilter)

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <div>
        <h1 className="text-2xl font-bold text-stone-900">Admin Oversight Dashboard</h1>
        <p className="mt-1 text-sm text-stone-600">Platform analytics and management across users, categories, products, and orders</p>
      </div>

      {error && <div className="vh-alert-error mt-6">{error}</div>}

      {/* KPI Cards */}
      {stats && (
        <section className="mt-6 space-y-4">
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <div className="rounded-2xl border border-stone-200 bg-white p-5 shadow-xs">
              <div className="flex items-center justify-between text-xs font-medium text-stone-500">
                <span>Total Users</span>
                <Users className="h-4 w-4 text-brand-700" />
              </div>
              <p className="mt-2 text-2xl font-bold text-stone-900">{stats.totalUsers}</p>
              <p className="mt-1 text-xs text-stone-500">
                {stats.totalFarmers} Farmers · {stats.totalCustomers} Customers
              </p>
            </div>

            <div className="rounded-2xl border border-stone-200 bg-white p-5 shadow-xs">
              <div className="flex items-center justify-between text-xs font-medium text-stone-500">
                <span>Listed Products</span>
                <ShoppingBag className="h-4 w-4 text-amber-600" />
              </div>
              <p className="mt-2 text-2xl font-bold text-stone-900">{stats.totalProducts}</p>
              <p className="mt-1 text-xs text-stone-500">Across {categories.length} categories</p>
            </div>

            <div className="rounded-2xl border border-stone-200 bg-white p-5 shadow-xs">
              <div className="flex items-center justify-between text-xs font-medium text-stone-500">
                <span>Total Orders</span>
                <Package className="h-4 w-4 text-indigo-600" />
              </div>
              <p className="mt-2 text-2xl font-bold text-stone-900">{stats.totalOrders}</p>
              <p className="mt-1 text-xs text-stone-500">
                {stats.ordersByStatus.DELIVERED ?? 0} delivered · {stats.ordersByStatus.PLACED ?? 0} placed
              </p>
            </div>

            <div className="rounded-2xl border border-stone-200 bg-white p-5 shadow-xs">
              <div className="flex items-center justify-between text-xs font-medium text-stone-500">
                <span>Platform Sales</span>
                <IndianRupee className="h-4 w-4 text-emerald-600" />
              </div>
              <p className="mt-2 text-2xl font-bold text-brand-800">{formatINR(stats.totalSales)}</p>
              <p className="mt-1 text-xs text-stone-500">Excludes cancelled orders</p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2 rounded-2xl border border-stone-200 bg-white px-4 py-3 text-xs">
            <span className="font-semibold text-stone-600">Orders by Status:</span>
            {(['PLACED', 'CONFIRMED', 'SHIPPED', 'DELIVERED', 'CANCELLED'] as OrderStatus[]).map((st) => (
              <span key={st} className="inline-flex items-center gap-1.5 rounded-full bg-stone-50 px-2.5 py-1">
                <OrderStatusBadge status={st} />
                <strong className="text-stone-900">{stats.ordersByStatus[st] ?? 0}</strong>
              </span>
            ))}
          </div>
        </section>
      )}

      {/* Tabs */}
      <div className="mt-8 flex flex-wrap gap-2 border-b border-stone-200">
        {(
          [
            ['users', `Users (${users.length})`],
            ['categories', `Categories (${categories.length})`],
            ['products', `Products (${products.length})`],
            ['orders', `Orders (${orders.length})`],
          ] as [AdminTab, string][]
        ).map(([key, label]) => (
          <button
            key={key}
            type="button"
            onClick={() => setTab(key)}
            className={`border-b-2 px-4 py-2.5 text-sm font-semibold transition ${
              tab === key
                ? 'border-brand-800 text-brand-800'
                : 'border-transparent text-stone-500 hover:text-stone-800'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {/* Users Tab */}
      {tab === 'users' && (
        <div className="mt-6 overflow-x-auto rounded-2xl border border-stone-200 bg-white shadow-xs">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-stone-200 bg-stone-50 text-xs font-semibold uppercase tracking-wider text-stone-500">
              <tr>
                <th className="px-4 py-3">User</th>
                <th className="px-4 py-3">Role</th>
                <th className="px-4 py-3">Farm / Contact</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-stone-100">
              {users.map((u) => (
                <tr key={u.id} className="hover:bg-stone-50/70">
                  <td className="px-4 py-3">
                    <p className="font-semibold text-stone-900">{u.name}</p>
                    <p className="text-xs text-stone-500">{u.email}</p>
                  </td>
                  <td className="px-4 py-3">
                    <RoleBadge role={u.role} />
                  </td>
                  <td className="px-4 py-3 text-xs text-stone-600">
                    {u.farmName && <p className="font-medium text-stone-800">{u.farmName}</p>}
                    <p>{u.phone || 'No phone'}</p>
                  </td>
                  <td className="px-4 py-3">
                    <span
                      className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                        u.active ? 'bg-emerald-100 text-emerald-800' : 'bg-red-100 text-red-800'
                      }`}
                    >
                      {u.active ? 'Active' : 'Disabled'}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-right">
                    {u.role === 'ADMIN' ? (
                      <span className="text-xs text-stone-400">Protected</span>
                    ) : (
                      <button
                        type="button"
                        disabled={busyTarget?.kind === 'user' && busyTarget.id === u.id}
                        onClick={() => void handleToggleUser(u)}
                        className={`rounded-xl border px-3 py-1.5 text-xs font-semibold transition disabled:opacity-60 ${
                          u.active
                            ? 'border-red-200 text-red-700 hover:bg-red-50'
                            : 'border-emerald-200 text-emerald-700 hover:bg-emerald-50'
                        }`}
                      >
                        {busyTarget?.kind === 'user' && busyTarget.id === u.id
                          ? 'Updating...'
                          : u.active
                            ? 'Disable'
                            : 'Activate'}
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Categories Tab */}
      {tab === 'categories' && (
        <AdminCategoriesTab
          categories={categories}
          onCategoriesChange={setCategories}
          onCategoryUpdated={async () => setProducts(await adminApi.getProducts())}
        />
      )}

      {/* Products Tab */}
      {tab === 'products' && (
        <div className="mt-6 overflow-x-auto rounded-2xl border border-stone-200 bg-white shadow-xs">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-stone-200 bg-stone-50 text-xs font-semibold uppercase tracking-wider text-stone-500">
              <tr>
                <th className="px-4 py-3">Product</th>
                <th className="px-4 py-3">Farm</th>
                <th className="px-4 py-3">Category</th>
                <th className="px-4 py-3">Price / Stock</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-stone-100">
              {products.map((p) => (
                <tr key={p.id} className="hover:bg-stone-50/70">
                  <td className="px-4 py-3">
                    <div className="flex items-center gap-3">
                      <ProductImage src={p.imageUrl} alt={p.name} className="h-11 w-11 shrink-0 rounded-lg" />
                      <span className="font-semibold text-stone-900">{p.name}</span>
                    </div>
                  </td>
                  <td className="px-4 py-3 text-xs text-stone-700">{p.farmName || p.farmerName}</td>
                  <td className="px-4 py-3 text-xs text-stone-600">{p.categoryName}</td>
                  <td className="px-4 py-3 text-xs">
                    <p className="font-semibold text-brand-800">
                      {formatINR(p.price)} / {p.unit}
                    </p>
                    <p className="text-stone-500">
                      {p.availableQuantity} {p.unit}
                    </p>
                  </td>
                  <td className="px-4 py-3">
                    <span
                      className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                        p.available ? 'bg-emerald-100 text-emerald-800' : 'bg-stone-100 text-stone-700'
                      }`}
                    >
                      {p.available ? 'Visible' : 'Hidden'}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-right">
                    <div className="inline-flex items-center gap-2">
                      <button
                        type="button"
                        disabled={
                          (busyTarget?.kind === 'product' && busyTarget.id === p.id) ||
                          (!p.available && p.availableQuantity <= 0)
                        }
                        title={
                          !p.available && p.availableQuantity <= 0
                            ? 'Out-of-stock products cannot be made visible'
                            : undefined
                        }
                        onClick={() => void handleToggleProduct(p)}
                        className="rounded-xl border border-stone-200 px-3 py-1.5 text-xs font-semibold text-stone-700 hover:bg-stone-50 disabled:cursor-not-allowed disabled:opacity-60"
                      >
                        {p.available ? 'Hide' : 'Enable'}
                      </button>
                      <button
                        type="button"
                        disabled={busyTarget?.kind === 'delete-product' && busyTarget.id === p.id}
                        onClick={() => void handleDeleteProduct(p)}
                        className="rounded-lg border border-red-200 p-1.5 text-red-700 hover:bg-red-50 disabled:opacity-60"
                        aria-label={`Delete ${p.name}`}
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Orders Tab */}
      {tab === 'orders' && (
        <div className="mt-6 space-y-4">
          <div className="flex flex-wrap gap-2">
            {(['ALL', 'PLACED', 'CONFIRMED', 'SHIPPED', 'DELIVERED', 'CANCELLED'] as const).map((statusOption) => (
              <button
                key={statusOption}
                type="button"
                onClick={() => setOrderFilter(statusOption)}
                className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                  orderFilter === statusOption
                    ? 'bg-brand-800 text-white'
                    : 'border border-stone-200 bg-white text-stone-700 hover:bg-stone-100'
                }`}
              >
                {statusOption}
              </button>
            ))}
          </div>

          {filteredOrders.length === 0 ? (
            <div className="rounded-2xl border border-stone-200 bg-white p-10 text-center text-sm text-stone-500">
              No orders in {orderFilter} state.
            </div>
          ) : (
            <div className="space-y-3">
              {filteredOrders.map((order) => {
                const nextOptions = ORDER_NEXT_STATUSES[order.status]
                return (
                  <article key={order.id} className="rounded-2xl border border-stone-200 bg-white p-5 shadow-xs">
                    <div className="flex flex-wrap items-start justify-between gap-4">
                      <div>
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="font-mono text-sm font-bold text-stone-900">{order.orderNumber}</span>
                          <OrderStatusBadge status={order.status} />
                          <PaymentStatusBadge status={order.paymentStatus} />
                        </div>
                        <p className="mt-1 text-xs text-stone-500">
                          {formatDateTime(order.createdAt)} · {order.paymentMethod} · Buyer:{' '}
                          <strong className="text-stone-800">{order.customerName}</strong> → Farm:{' '}
                          <strong className="text-stone-800">{order.farmName || order.farmerName}</strong>
                        </p>
                        {order.shippingAddress && (
                          <p className="mt-0.5 text-xs text-stone-500">Ship to: {order.shippingAddress}</p>
                        )}
                      </div>

                      <div className="flex flex-wrap items-center gap-3">
                        <span className="text-base font-bold text-brand-800">{formatINR(order.totalAmount)}</span>
                        {nextOptions.map((nextSt) => (
                          <button
                            key={nextSt}
                            type="button"
                            disabled={busyTarget?.kind === 'order' && busyTarget.id === order.id}
                            onClick={() => void handleOrderStatus(order, nextSt)}
                            className={`rounded-xl px-3 py-1.5 text-xs font-semibold transition disabled:opacity-60 ${
                              nextSt === 'CANCELLED'
                                ? 'border border-red-200 text-red-700 hover:bg-red-50'
                                : 'bg-brand-800 text-white hover:bg-brand-900'
                            }`}
                          >
                            Mark {nextSt}
                          </button>
                        ))}
                      </div>
                    </div>

                    <OrderItemsList items={order.items} textSizeClass="text-xs" />
                  </article>
                )
              })}
            </div>
          )}
        </div>
      )}
    </div>
  )
}
