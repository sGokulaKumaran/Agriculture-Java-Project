import { Image as ImageIcon, Loader2, Upload, X } from 'lucide-react'
import { useRef, useState, type ChangeEvent, type FormEvent } from 'react'
import { catalogApi, extractErrorMessage } from '../../api'
import type { Category, Product } from '../../types'
import { ProductImage } from '../ProductImage'

const PRODUCT_UNITS = ['kg', 'g', 'quintal', 'litre', 'dozen', 'pack'] as const
const MAX_UPLOAD_BYTES = 5 * 1024 * 1024
const ALLOWED_IMAGE_MIME = new Set(['image/jpeg', 'image/png', 'image/webp'])
const ALLOWED_IMAGE_EXT_RE = /\.(jpe?g|png|webp)$/i

function isValidImageSource(value: string): boolean {
  return /^https?:\/\/.+/i.test(value) || /^\/(images|uploads)\/.+$/.test(value)
}

const IMAGE_PRESETS = [
  { label: 'Tomatoes', url: '/images/products/country-tomatoes.jpg' },
  { label: 'Greens', url: '/images/products/palak-spinach.jpg' },
  { label: 'Mangoes', url: '/images/products/alphonso-mangoes.jpg' },
  { label: 'Rice', url: '/images/products/seeraga-samba-rice.jpg' },
  { label: 'Turmeric', url: '/images/products/turmeric-powder.jpg' },
  { label: 'Seed Kit', url: '/images/products/kitchen-seed-kit.jpg' },
  { label: 'Honey', url: '/images/products/forest-honey.jpg' },
] as const

interface ProductFormModalProps {
  open: boolean
  product: Product | null
  categories: Category[]
  onClose: () => void
  onSaved: (saved: Product, isEdit: boolean) => void
}

function ProductFormBody({
  product,
  categories,
  onClose,
  onSaved,
}: Omit<ProductFormModalProps, 'open'>) {
  const isEdit = Boolean(product)
  const fileInputRef = useRef<HTMLInputElement>(null)
  const [name, setName] = useState(product?.name || '')
  const [categoryId, setCategoryId] = useState<number>(product?.categoryId || categories[0]?.id || 0)
  const [price, setPrice] = useState(product ? String(product.price) : '')
  const [unit, setUnit] = useState(product?.unit || 'kg')
  const [availableQuantity, setAvailableQuantity] = useState(product ? String(product.availableQuantity) : '')
  const [description, setDescription] = useState(product?.description || '')
  const [originLocation, setOriginLocation] = useState(product?.originLocation || '')
  const [harvestDetails, setHarvestDetails] = useState(product?.harvestDetails || '')
  const [imageUrl, setImageUrl] = useState(product?.imageUrl || '')
  const [available, setAvailable] = useState(product ? product.available : true)
  const [submitting, setSubmitting] = useState(false)
  const [uploadingImage, setUploadingImage] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const isBusy = submitting || uploadingImage

  const handleImageFileChange = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    e.target.value = ''
    if (!file) return

    setError(null)
    const hasValidType = file.type
      ? ALLOWED_IMAGE_MIME.has(file.type.toLowerCase())
      : ALLOWED_IMAGE_EXT_RE.test(file.name)
    if (!hasValidType) {
      setError('Please select a JPG, PNG, or WEBP image file.')
      return
    }
    if (file.size > MAX_UPLOAD_BYTES) {
      setError('Uploaded image file must be 5 MB or smaller.')
      return
    }

    setUploadingImage(true)
    try {
      const uploadedPath = await catalogApi.uploadProductImage(file)
      setImageUrl(uploadedPath)
    } catch (err) {
      setError(extractErrorMessage(err))
    } finally {
      setUploadingImage(false)
    }
  }

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)

    const parsedPrice = Number(price)
    const parsedQty = Number(availableQuantity)
    const trimmedImageUrl = imageUrl.trim()
    if (name.trim().length < 2) {
      setError('Product name must be at least 2 characters.')
      return
    }
    if (!categoryId) {
      setError('Please select a category.')
      return
    }
    if (!Number.isFinite(parsedPrice) || parsedPrice <= 0) {
      setError('Price must be greater than zero.')
      return
    }
    if (!Number.isInteger(parsedQty) || parsedQty < 0) {
      setError('Quantity must be a whole number (0 or greater).')
      return
    }
    if (trimmedImageUrl && !isValidImageSource(trimmedImageUrl)) {
      setError('Image path must start with http(s)://, /images/, or /uploads/.')
      return
    }

    setSubmitting(true)
    try {
      const payload = {
        name: name.trim(),
        categoryId,
        price: parsedPrice,
        unit,
        availableQuantity: parsedQty,
        description: description.trim() || undefined,
        originLocation: originLocation.trim() || undefined,
        harvestDetails: harvestDetails.trim() || undefined,
        imageUrl: trimmedImageUrl || undefined,
        available: parsedQty > 0 ? available : false,
      }
      const saved = product
        ? await catalogApi.updateProduct(product.id, payload)
        : await catalogApi.createProduct(payload)
      onSaved(saved, isEdit)
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to save product'))
    } finally {
      setSubmitting(false)
    }
  }

  const isZeroStock = availableQuantity.trim() !== '' && Number(availableQuantity) <= 0

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
      <div className="max-h-[92vh] w-full max-w-2xl overflow-y-auto rounded-2xl bg-white p-6 shadow-xl">
        <div className="flex items-center justify-between border-b border-stone-200 pb-4">
          <h2 className="text-lg font-bold text-stone-900">
            {isEdit ? 'Edit Product Listing' : 'Add New Farm Produce'}
          </h2>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg p-1.5 text-stone-400 hover:bg-stone-100 hover:text-stone-700"
            aria-label="Close modal"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {error && <div className="vh-alert-error mt-4">{error}</div>}

        <form onSubmit={handleSubmit} className="mt-5 space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="prod-name" className="mb-1 block text-sm font-medium text-stone-700">
                Product Name *
              </label>
              <input
                id="prod-name"
                type="text"
                required
                minLength={2}
                maxLength={150}
                value={name}
                onChange={(e) => setName(e.target.value)}
                placeholder="e.g. Organic Country Tomatoes"
                className="vh-input"
              />
            </div>

            <div>
              <label htmlFor="prod-cat" className="mb-1 block text-sm font-medium text-stone-700">
                Category *
              </label>
              <select
                id="prod-cat"
                value={categories.length === 0 ? 0 : categoryId}
                disabled={categories.length === 0}
                onChange={(e) => setCategoryId(Number(e.target.value))}
                className="vh-input bg-white disabled:bg-stone-100 disabled:text-stone-500"
              >
                {categories.length === 0 ? (
                  <option value={0} disabled>
                    No categories available
                  </option>
                ) : (
                  categories.map((cat) => (
                    <option key={cat.id} value={cat.id}>
                      {cat.name}
                    </option>
                  ))
                )}
              </select>
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-3">
            <div>
              <label htmlFor="prod-price" className="mb-1 block text-sm font-medium text-stone-700">
                Price (₹) *
              </label>
              <input
                id="prod-price"
                type="number"
                step="0.01"
                min="0.01"
                required
                value={price}
                onChange={(e) => setPrice(e.target.value)}
                placeholder="45.00"
                className="vh-input"
              />
            </div>

            <div>
              <label htmlFor="prod-unit" className="mb-1 block text-sm font-medium text-stone-700">
                Unit *
              </label>
              <select
                id="prod-unit"
                value={unit}
                onChange={(e) => setUnit(e.target.value)}
                className="vh-input bg-white"
              >
                {PRODUCT_UNITS.map((u) => (
                  <option key={u} value={u}>
                    {u}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label htmlFor="prod-qty" className="mb-1 block text-sm font-medium text-stone-700">
                Available Stock *
              </label>
              <input
                id="prod-qty"
                type="number"
                min="0"
                step="1"
                required
                value={availableQuantity}
                onChange={(e) => setAvailableQuantity(e.target.value)}
                placeholder="100"
                className="vh-input"
              />
            </div>
          </div>

          <div>
            <label htmlFor="prod-desc" className="mb-1 block text-sm font-medium text-stone-700">
              Description
            </label>
            <textarea
              id="prod-desc"
              rows={2}
              maxLength={1200}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Harvest freshness, variety, and growing notes"
              className="vh-input"
            />
          </div>

          <div>
            <label htmlFor="prod-origin" className="mb-1 block text-sm font-medium text-stone-700">
              Origin Location
            </label>
            <input
              id="prod-origin"
              type="text"
              maxLength={150}
              value={originLocation}
              onChange={(e) => setOriginLocation(e.target.value)}
              placeholder="e.g. Pollachi, Coimbatore, Tamil Nadu (defaults to farm address)"
              className="vh-input"
            />
          </div>

          <div>
            <label htmlFor="prod-harvest" className="mb-1 block text-sm font-medium text-stone-700">
              Harvest Details
            </label>
            <textarea
              id="prod-harvest"
              rows={2}
              maxLength={500}
              value={harvestDetails}
              onChange={(e) => setHarvestDetails(e.target.value)}
              placeholder="e.g. Hand-picked daily at dawn; cured/packed fresh"
              className="vh-input"
            />
          </div>

          {/* Image URL + File Upload + Preset Picker + Live Preview */}
          <div className="rounded-xl border border-stone-200 bg-stone-50 p-4">
            <div className="grid gap-4 sm:grid-cols-3 sm:items-center">
              <div className="sm:col-span-2">
                <div className="mb-1 flex flex-wrap items-center justify-between gap-2">
                  <label htmlFor="prod-img" className="flex items-center gap-1.5 text-sm font-medium text-stone-700">
                    <ImageIcon className="h-4 w-4 text-brand-700" />
                    Image URL or Uploaded File
                  </label>
                  <button
                    type="button"
                    disabled={isBusy}
                    onClick={() => fileInputRef.current?.click()}
                    className="inline-flex items-center gap-1.5 rounded-lg border border-brand-200 bg-white px-2.5 py-1 text-xs font-semibold text-brand-800 hover:bg-brand-50 disabled:cursor-not-allowed disabled:opacity-60"
                  >
                    {uploadingImage ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <Upload className="h-3.5 w-3.5" />}
                    {uploadingImage ? 'Uploading...' : 'Upload Image File'}
                  </button>
                  <input
                    ref={fileInputRef}
                    type="file"
                    accept="image/png,image/jpeg,image/webp"
                    onChange={handleImageFileChange}
                    className="hidden"
                  />
                </div>
                <input
                  id="prod-img"
                  type="text"
                  maxLength={1000}
                  value={imageUrl}
                  onChange={(e) => setImageUrl(e.target.value)}
                  placeholder="https://... or /uploads/products/..."
                  className="vh-input bg-white"
                />
                <p className="mt-1 text-[11px] text-stone-500">
                  Paste any HTTPS image URL or upload a local JPG, PNG, or WEBP file (max 5 MB).
                </p>
                <div className="mt-2 flex flex-wrap items-center gap-1.5">
                  <span className="text-[11px] font-medium text-stone-500">Quick presets:</span>
                  {IMAGE_PRESETS.map((preset) => (
                    <button
                      key={preset.label}
                      type="button"
                      onClick={() => setImageUrl(preset.url)}
                      className="rounded-full border border-stone-200 bg-white px-2.5 py-0.5 text-[11px] font-medium text-stone-700 hover:border-brand-600 hover:text-brand-800"
                    >
                      {preset.label}
                    </button>
                  ))}
                </div>
              </div>

              <div className="overflow-hidden rounded-xl border border-stone-200 bg-white">
                <ProductImage src={imageUrl.trim()} alt={name || 'Product preview'} className="h-28 w-full" />
              </div>
            </div>
          </div>

          <div>
            <label
              className={`inline-flex items-center gap-2 text-sm font-medium ${
                isZeroStock ? 'cursor-not-allowed text-stone-400' : 'cursor-pointer text-stone-700'
              }`}
            >
              <input
                type="checkbox"
                checked={!isZeroStock && available}
                disabled={isZeroStock}
                onChange={(e) => setAvailable(e.target.checked)}
                className="h-4 w-4 rounded accent-brand-800 disabled:cursor-not-allowed"
              />
              Mark product as available in marketplace
            </label>
            {isZeroStock && (
              <p className="mt-1 text-xs text-amber-700">
                Stock is 0 — this product will stay hidden from the marketplace until stock is added.
              </p>
            )}
          </div>

          <div className="flex justify-end gap-3 border-t border-stone-200 pt-4">
            <button
              type="button"
              disabled={isBusy}
              onClick={onClose}
              className="rounded-xl border border-stone-200 px-4 py-2 text-sm font-medium text-stone-700 hover:bg-stone-50"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={isBusy || categories.length === 0}
              className="vh-btn-primary px-5 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
              {isEdit ? 'Save Changes' : 'Publish Produce'}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}

export function ProductFormModal({ open, product, categories, onClose, onSaved }: ProductFormModalProps) {
  if (!open) return null
  return (
    <ProductFormBody
      key={product ? `edit-${product.id}` : 'create-new'}
      product={product}
      categories={categories}
      onClose={onClose}
      onSaved={onSaved}
    />
  )
}
