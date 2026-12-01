import { createContext, useContext } from 'react'
import type { Cart } from '../types'

export interface CartContextValue {
  cart: Cart
  loading: boolean
  itemCount: number
  refreshCart: () => Promise<void>
  addToCart: (productId: number, quantity?: number) => Promise<void>
  updateQuantity: (itemId: number, quantity: number) => Promise<void>
  removeItem: (itemId: number) => Promise<void>
  clearCart: () => Promise<void>
}

export const EMPTY_CART: Cart = {
  items: [],
  totalItems: 0,
  totalAmount: 0,
}

export const CartContext = createContext<CartContextValue | undefined>(undefined)

export function useCart(): CartContextValue {
  const ctx = useContext(CartContext)
  if (!ctx) {
    throw new Error('useCart must be used within CartProvider')
  }
  return ctx
}
