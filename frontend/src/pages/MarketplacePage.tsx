import { ChevronLeft, ChevronRight, Filter, Loader2, MapPin, Plus, Search, ShoppingBag, Sparkles } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { catalogApi, extractErrorMessage } from '../api'
import { ProductImage } from '../components/ProductImage'
import { useCustomerCartAction } from '../hooks/useCustomerCartAction'
import type { Category, Product } from '../types'
import { formatINR, isProductInStock } from '../utils/formatters'

const PAGE_SIZE = 24

export function MarketplacePage() {
  const { getInCartQuantity, getRemainingAddable, addProductToCart } = useCustomerCartAction()

  const [categories, setCategories] = useState<Category[]>([])
  const [products, setProducts] = useState<Product[]>([])
  const [search, setSearch] = useState('')
  const [debouncedSearch, setDebouncedSearch] = useState('')
  const [selectedCategoryId, setSelectedCategoryId] = useState<number | null>(null)
  const [inStockOnly, setInStockOnly] = useState(false)
  const [pageState, setPageState] = useState<{ key: string; page: number }>({ key: '', page: 1 })
  const [loadedKey, setLoadedKey] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [addingId, setAddingId] = useState<number | null>(null)

  const filterKey = `${debouncedSearch}|${selectedCategoryId ?? ''}|${inStockOnly}`
  const loading = loadedKey !== filterKey
  const totalPages = Math.max(1, Math.ceil(products.length / PAGE_SIZE))
  const requestedPage = pageState.key === filterKey ? pageState.page : 1
  const currentPage = Math.min(Math.max(1, requestedPage), totalPages)
  const pageStart = (currentPage - 1) * PAGE_SIZE
  const visibleProducts = products.slice(pageStart, pageStart + PAGE_SIZE)

  const goToPage = (page: number) => {
    setPageState({ key: filterKey, page })
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  useEffect(() => {
    const timer = window.setTimeout(() => setDebouncedSearch(search), 250)
    return () => window.clearTimeout(timer)
  }, [search])

  useEffect(() => {
    let cancelled = false
    catalogApi
      .getCategories()
      .then((list) => {
        if (!cancelled) setCategories(list)
      })
      .catch(() => {
        /* categories filter falls back to All */
      })
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    let cancelled = false
    catalogApi
      .getProducts({
        search: debouncedSearch,
        categoryId: selectedCategoryId,
        inStockOnly,
      })
      .then((list) => {
        if (!cancelled) {
          setProducts(list)
          setError(null)
          setLoadedKey(filterKey)
        }
      })
      .catch((err) => {
        if (!cancelled) {
          setProducts([])
          setError(extractErrorMessage(err, 'Failed to load marketplace products'))
          setLoadedKey(filterKey)
        }
      })
    return () => {
      cancelled = true
    }
  }, [debouncedSearch, selectedCategoryId, inStockOnly, filterKey])

  const handleQuickAdd = async (product: Product) => {
    setAddingId(product.id)
    try {
      await addProductToCart(product, 1, false)
    } finally {
      setAddingId(null)
    }
  }

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      {/* Hero Banner */}
      <section className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-brand-900 via-brand-800 to-brand-700 px-6 py-10 text-white shadow-md sm:px-10 sm:py-12">
        <div className="relative z-10 max-w-2xl">
          <span className="inline-flex items-center gap-1.5 rounded-full bg-white/15 px-3 py-1 text-xs font-semibold tracking-wide text-brand-100 backdrop-blur">
            <Sparkles className="h-3.5 w-3.5 text-harvest-500" />
            Direct Farm-to-Kitchen Marketplace
          </span>
          <h1 className="mt-4 text-3xl font-bold tracking-tight sm:text-4xl">
            Fresh harvests straight from trusted local growers
          </h1>
          <p className="mt-3 text-sm leading-relaxed text-brand-100 sm:text-base">
            Browse farm-grown vegetables, orchard fruits, heirloom grains, pulses, and natural spices with transparent pricing and live harvest stock.
          </p>

          <div className="mt-6 flex flex-col gap-3 sm:flex-row sm:items-center">
            <div className="relative flex-1">
              <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-stone-400" />
              <input
                type="search"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search tomatoes, rice, turmeric, honey..."
                className="w-full rounded-xl bg-white py-3 pl-10 pr-4 text-sm text-stone-900 placeholder:text-stone-400 shadow-sm outline-none focus:ring-2 focus:ring-harvest-500"
              />
            </div>
            <label className="inline-flex cursor-pointer items-center gap-2 rounded-xl bg-white/15 px-4 py-3 text-sm font-medium text-white backdrop-blur transition hover:bg-white/20">
              <input
                type="checkbox"
                checked={inStockOnly}
                onChange={(e) => setInStockOnly(e.target.checked)}
                className="h-4 w-4 rounded accent-harvest-500"
              />
              In Stock Only
            </label>
          </div>
        </div>
      </section>

      {/* Category Filter Chips */}
      <section className="mt-6 flex items-center gap-2 overflow-x-auto pb-2">
        <span className="inline-flex shrink-0 items-center gap-1 text-xs font-semibold uppercase tracking-wider text-stone-500">
          <Filter className="h-3.5 w-3.5" />
          Category:
        </span>
        <button
          type="button"
          onClick={() => setSelectedCategoryId(null)}
          className={`shrink-0 rounded-full px-4 py-1.5 text-sm font-medium transition ${
            selectedCategoryId === null
              ? 'bg-brand-800 text-white shadow-xs'
              : 'border border-stone-200 bg-white text-stone-700 hover:bg-stone-100'
          }`}
        >
          All Product
        </button>
        {categories.map((cat) => (
          <button
            key={cat.id}
            type="button"
            onClick={() => setSelectedCategoryId(cat.id)}
            className={`shrink-0 rounded-full px-4 py-1.5 text-sm font-medium transition ${
              selectedCategoryId === cat.id
                ? 'bg-brand-800 text-white shadow-xs'
                : 'border border-stone-200 bg-white text-stone-700 hover:bg-stone-100'
            }`}
          >
            {cat.name}
          </button>
        ))}
      </section>

      {error && <div className="vh-alert-error mt-6">{error}</div>}

      {loading ? (
        <div className="mt-8 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {Array.from({ length: 8 }).map((_, idx) => (
            <div key={idx} className="h-80 animate-pulse rounded-2xl border border-stone-200 bg-white p-4">
              <div className="h-44 rounded-xl bg-stone-100" />
              <div className="mt-4 h-4 w-3/4 rounded bg-stone-100" />
              <div className="mt-2 h-3 w-1/2 rounded bg-stone-100" />
              <div className="mt-6 h-9 rounded-xl bg-stone-100" />
            </div>
          ))}
        </div>
      ) : !error && products.length === 0 ? (
        <div className="mt-10 rounded-2xl border border-stone-200 bg-white p-12 text-center shadow-xs">
          <ShoppingBag className="mx-auto h-10 w-10 text-stone-400" />
          <h2 className="mt-3 text-lg font-semibold text-stone-900">No products match your filters</h2>
          <p className="mt-1 text-sm text-stone-600">Try clearing your search term or selecting a different category.</p>
          <button
            type="button"
            onClick={() => {
              setSearch('')
              setSelectedCategoryId(null)
              setInStockOnly(false)
            }}
            className="mt-5 rounded-xl border border-stone-200 px-4 py-2 text-sm font-medium text-stone-700 hover:bg-stone-50"
          >
            Reset Filters
          </button>
        </div>
      ) : (
        <>
          <div className="mt-5 flex flex-wrap items-center justify-between gap-2 text-xs font-medium text-stone-600">
            <span>
              Showing {pageStart + 1}–{Math.min(pageStart + PAGE_SIZE, products.length)} of {products.length} fresh
              harvests
            </span>
            {totalPages > 1 && (
              <span>
                Page {currentPage} of {totalPages}
              </span>
            )}
          </div>

          <div className="mt-4 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
            {visibleProducts.map((product) => {
            const inStock = isProductInStock(product)
            const inCartQty = getInCartQuantity(product.id)
            const remaining = getRemainingAddable(product)
            const maxedInCart = inStock && remaining === 0

            return (
              <article
                key={product.id}
                className="group flex flex-col overflow-hidden rounded-2xl border border-stone-200 bg-white shadow-xs transition hover:-translate-y-0.5 hover:shadow-md"
              >
                <Link to={`/products/${product.id}`} className="relative block overflow-hidden">
                  <ProductImage
                    src={product.imageUrl}
                    alt={product.name}
                    className="h-48 w-full transition duration-300 group-hover:scale-105"
                  />
                  <span className="absolute left-3 top-3 rounded-full bg-white/95 px-2.5 py-0.5 text-[11px] font-semibold text-stone-800 shadow-xs">
                    {product.categoryName}
                  </span>
                  <span
                    className={`absolute right-3 top-3 rounded-full px-2.5 py-0.5 text-[11px] font-semibold shadow-xs ${
                      !inStock ? 'bg-red-100 text-red-800' : 'bg-emerald-100 text-emerald-800'
                    }`}
                  >
                    {!inStock ? 'Out of stock' : `${product.availableQuantity} ${product.unit} left`}
                  </span>
                </Link>

                <div className="flex flex-1 flex-col p-4">
                  <Link
                    to={`/products/${product.id}`}
                    className="line-clamp-1 text-base font-semibold text-stone-900 hover:text-brand-800"
                  >
                    {product.name}
                  </Link>
                  <p className="mt-1 flex items-center gap-1 text-xs text-stone-500">
                    <MapPin className="h-3.5 w-3.5 shrink-0 text-brand-700" />
                    <span className="truncate">
                      {product.originLocation || product.farmName || product.farmerName}
                    </span>
                  </p>
                  {product.description && (
                    <p className="mt-2 line-clamp-2 text-xs leading-relaxed text-stone-600">{product.description}</p>
                  )}

                  <div className="mt-auto flex items-center justify-between pt-4">
                    <div>
                      <span className="text-lg font-bold text-stone-900">{formatINR(product.price)}</span>
                      <span className="text-xs text-stone-500"> / {product.unit}</span>
                    </div>

                    <button
                      type="button"
                      disabled={!inStock || maxedInCart || addingId === product.id}
                      onClick={() => void handleQuickAdd(product)}
                      className="inline-flex items-center gap-1.5 rounded-xl bg-brand-800 px-3.5 py-2 text-xs font-semibold text-white transition hover:bg-brand-900 disabled:cursor-not-allowed disabled:bg-stone-200 disabled:text-stone-500"
                    >
                      {addingId === product.id ? (
                        <Loader2 className="h-3.5 w-3.5 animate-spin" />
                      ) : (
                        <Plus className="h-3.5 w-3.5" />
                      )}
                      {!inStock ? 'Sold Out' : maxedInCart ? `Max (${inCartQty})` : 'Add'}
                    </button>
                  </div>
                </div>
              </article>
            )
          })}
          </div>

          {totalPages > 1 && (
            <nav
              aria-label="Catalog pagination"
              className="mt-8 flex flex-wrap items-center justify-center gap-2"
            >
              <button
                type="button"
                disabled={currentPage <= 1}
                onClick={() => goToPage(currentPage - 1)}
                className="inline-flex items-center gap-1 rounded-xl border border-stone-200 bg-white px-3 py-2 text-xs font-semibold text-stone-700 transition hover:bg-stone-50 disabled:cursor-not-allowed disabled:opacity-50"
              >
                <ChevronLeft className="h-4 w-4" />
                Prev
              </button>
              {Array.from({ length: totalPages }, (_, idx) => idx + 1).map((pageNum) => (
                <button
                  key={pageNum}
                  type="button"
                  onClick={() => goToPage(pageNum)}
                  className={`h-9 min-w-9 rounded-xl px-3 text-xs font-semibold transition ${
                    pageNum === currentPage
                      ? 'bg-brand-800 text-white shadow-xs'
                      : 'border border-stone-200 bg-white text-stone-700 hover:bg-stone-50'
                  }`}
                >
                  {pageNum}
                </button>
              ))}
              <button
                type="button"
                disabled={currentPage >= totalPages}
                onClick={() => goToPage(currentPage + 1)}
                className="inline-flex items-center gap-1 rounded-xl border border-stone-200 bg-white px-3 py-2 text-xs font-semibold text-stone-700 transition hover:bg-stone-50 disabled:cursor-not-allowed disabled:opacity-50"
              >
                Next
                <ChevronRight className="h-4 w-4" />
              </button>
            </nav>
          )}
        </>
      )}
    </div>
  )
}
