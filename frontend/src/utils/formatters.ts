import type { CartItem } from '../types'

const inrFormatter = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
})

export function formatINR(amount: number): string {
  return inrFormatter.format(amount)
}

export function formatDateTime(iso?: string | null): string {
  if (!iso) return '—'
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return '—'
  return date.toLocaleString('en-IN', {
    dateStyle: 'medium',
    timeStyle: 'short',
  })
}

export function formatDate(iso?: string | null): string {
  if (!iso) return '—'
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return '—'
  return date.toLocaleDateString('en-IN', {
    dateStyle: 'medium',
  })
}

export function isProductInStock(product: { available: boolean; availableQuantity: number }): boolean {
  return product.available && product.availableQuantity > 0
}

export function hasInvalidCartItems(
  items: readonly Pick<CartItem, 'available' | 'availableQuantity' | 'quantity'>[],
): boolean {
  return items.some(
    (item) => !item.available || item.availableQuantity <= 0 || item.quantity > item.availableQuantity,
  )
}
