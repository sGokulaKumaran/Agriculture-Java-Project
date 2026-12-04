import { ArrowLeft, CheckCircle2, Loader2, MapPin, Minus, Plus, ShoppingCart, Sprout, Tractor } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { catalogApi, extractErrorMessage } from '../api'
import { ProductImage } from '../components/ProductImage'
import { useCustomerCartAction } from '../hooks/useCustomerCartAction'
import type { Product } from '../types'
import { formatINR, isProductInStock } from '../utils/formatters'

function ProductDetailsContent({ id }: { id?: string }) {
  const { getInCartQuantity, getRemainingAddable, addProductToCart } = useCustomerCartAction()

  const productId = Number(id)
  const isValidId = Number.isFinite(productId) && productId > 0

  const [product, setProduct] = useState<Product | null>(null)
  const [quantity, setQuantity] = useState(1)
  const [loading, setLoading] = useState(isValidId)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(isValidId ? null : 'Invalid product ID.')

  useEffect(() => {
    if (!isValidId) return
    let cancelled = false
    catalogApi
      .getProductById(productId)
      .then((item) => {
        if (!cancelled) {
          setProduct(item)
          setQuantity(item.availableQuantity > 0 ? 1 : 0)
        }
      })
      .catch((err) => {
        if (!cancelled) setError(extractErrorMessage(err, 'Product not found'))
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [isValidId, productId])

  if (loading) {
    return (
      <div className="flex min-h-[55vh] items-center justify-center">
        <Loader2 className="h-6 w-6 animate-spin text-brand-700" />
      </div>
    )
  }

  if (error || !product) {
    return (
      <div className="mx-auto max-w-xl px-4 py-16 text-center">
        <div className="vh-alert-error">{error || 'Product not found'}</div>
        <Link to="/" className="mt-6 inline-flex items-center gap-2 text-sm font-semibold text-brand-800 hover:underline">
          <ArrowLeft className="h-4 w-4" />
          Back to Marketplace
        </Link>
      </div>
    )
  }

  const inStock = isProductInStock(product)
  const inCartQty = getInCartQuantity(product.id)
  const remainingAddable = getRemainingAddable(product)
  const clampedQuantity = remainingAddable > 0 ? Math.min(Math.max(1, quantity), remainingAddable) : 0

  const handleAdd = async (goToCart: boolean) => {
    if (clampedQuantity <= 0) return
    setSubmitting(true)
    try {
      await addProductToCart(product, clampedQuantity, goToCart)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="mx-auto max-w-5xl px-4 py-8 sm:px-6 lg:px-8">
      <Link to="/" className="inline-flex items-center gap-1.5 text-sm font-medium text-stone-600 hover:text-brand-800">
        <ArrowLeft className="h-4 w-4" />
        Back to Marketplace
      </Link>

      <div className="mt-6 grid gap-8 rounded-3xl border border-stone-200 bg-white p-6 shadow-sm md:grid-cols-2 md:p-8">
        <div className="overflow-hidden rounded-2xl border border-stone-100">
          <ProductImage src={product.imageUrl} alt={product.name} className="h-80 w-full md:h-full md:min-h-[360px]" />
        </div>

        <div className="flex flex-col">
          <div className="flex flex-wrap items-center gap-2">
            <span className="rounded-full bg-brand-100 px-3 py-1 text-xs font-semibold text-brand-900">
              {product.categoryName}
            </span>
            <span
              className={`rounded-full px-3 py-1 text-xs font-semibold ${
                !inStock ? 'bg-red-100 text-red-800' : 'bg-emerald-100 text-emerald-800'
              }`}
            >
              {!inStock ? 'Out of stock' : `${product.availableQuantity} ${product.unit} available`}
            </span>
          </div>

          <h1 className="mt-4 text-2xl font-bold text-stone-900 sm:text-3xl">{product.name}</h1>

          <div className="mt-3 flex items-baseline gap-1.5">
            <span className="text-3xl font-bold text-brand-800">{formatINR(product.price)}</span>
            <span className="text-sm text-stone-500">per {product.unit}</span>
          </div>

          <div className="mt-5 rounded-2xl border border-stone-200 bg-stone-50 p-4">
            <div className="flex items-center gap-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-amber-100 text-amber-800">
                <Tractor className="h-5 w-5" />
              </div>
              <div>
                <p className="text-xs font-medium text-stone-500">Grown &amp; Sold By</p>
                <p className="text-sm font-semibold text-stone-900">{product.farmName || product.farmerName}</p>
                {product.farmName && <p className="text-xs text-stone-600">Farmer: {product.farmerName}</p>}
                {product.originLocation && (
                  <p className="mt-1 flex items-center gap-1 text-xs font-medium text-brand-800">
                    <MapPin className="h-3.5 w-3.5 shrink-0" />
                    <span>Origin: {product.originLocation}</span>
                  </p>
                )}
              </div>
            </div>
          </div>

          <div className="mt-5">
            <h2 className="text-sm font-semibold text-stone-900">About this produce</h2>
            <p className="mt-1.5 text-sm leading-relaxed text-stone-600">
              {product.description || 'Freshly harvested agricultural produce direct from the farmer.'}
            </p>
          </div>

          {product.harvestDetails && (
            <div className="mt-4 rounded-2xl border border-brand-100 bg-brand-50/60 p-4">
              <h2 className="text-sm font-semibold text-brand-950">Harvest &amp; Handling Details</h2>
              <p className="mt-1 text-sm leading-relaxed text-brand-900">{product.harvestDetails}</p>
            </div>
          )}

          <div className="mt-auto pt-6">
            {!inStock ? (
              <div className="flex items-center gap-2 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm font-medium text-red-800">
                <Sprout className="h-4 w-4" />
                Currently out of stock. Check back soon for the next harvest!
              </div>
            ) : remainingAddable <= 0 ? (
              <div className="space-y-3">
                <div className="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm font-medium text-amber-900">
                  All {product.availableQuantity} {product.unit} available are already in your cart.
                </div>
                <Link to="/cart" className="vh-btn-primary w-full py-3">
                  <ShoppingCart className="h-4 w-4" />
                  Go to Cart
                </Link>
              </div>
            ) : (
              <div className="space-y-4">
                <div className="flex flex-wrap items-center gap-4">
                  <span className="text-sm font-medium text-stone-700">Quantity ({product.unit})</span>
                  <div className="inline-flex items-center rounded-xl border border-stone-300 bg-white">
                    <button
                      type="button"
                      onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                      className="p-2.5 text-stone-600 hover:text-stone-900"
                      aria-label="Decrease quantity"
                    >
                      <Minus className="h-4 w-4" />
                    </button>
                    <span className="min-w-[2.5rem] text-center text-sm font-semibold text-stone-900">
                      {clampedQuantity}
                    </span>
                    <button
                      type="button"
                      onClick={() => setQuantity((q) => Math.min(remainingAddable, q + 1))}
                      className="p-2.5 text-stone-600 hover:text-stone-900"
                      aria-label="Increase quantity"
                    >
                      <Plus className="h-4 w-4" />
                    </button>
                  </div>
                  {inCartQty > 0 && (
                    <span className="text-xs font-medium text-stone-500">
                      ({inCartQty} {product.unit} in cart, {remainingAddable} more available)
                    </span>
                  )}
                </div>

                <div className="grid gap-3 sm:grid-cols-2">
                  <button
                    type="button"
                    disabled={submitting}
                    onClick={() => void handleAdd(false)}
                    className="vh-btn-primary py-3"
                  >
                    {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <ShoppingCart className="h-4 w-4" />}
                    Add to Cart
                  </button>
                  <button
                    type="button"
                    disabled={submitting}
                    onClick={() => void handleAdd(true)}
                    className="inline-flex items-center justify-center gap-2 rounded-xl border border-brand-800 bg-brand-50 px-4 py-3 text-sm font-semibold text-brand-900 transition hover:bg-brand-100 disabled:opacity-60"
                  >
                    <CheckCircle2 className="h-4 w-4" />
                    Buy Now
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  )
}

export function ProductDetailsPage() {
  const { id } = useParams<{ id: string }>()
  return <ProductDetailsContent key={id ?? 'missing'} id={id} />
}
