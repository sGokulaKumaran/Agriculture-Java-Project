import { useCallback, useEffect, useRef, useState, type ReactNode } from 'react'
import { cartApi } from '../api'
import type { Cart } from '../types'
import { useAuth } from './useAuth'
import { CartContext, EMPTY_CART } from './useCart'

interface ScopedCartState {
  ownerId: number | null
  cart: Cart
}

export function CartProvider({ children }: { children: ReactNode }) {
  const { user, isAuthenticated } = useAuth()
  const [cartState, setCartState] = useState<ScopedCartState>({ ownerId: null, cart: EMPTY_CART })
  const [loading, setLoading] = useState(false)
  const requestSeqRef = useRef(0)

  const customerId = isAuthenticated && user?.role === 'CUSTOMER' ? user.id : null

  const syncCart = useCallback((targetCustomerId: number, isCancelled: () => boolean) => {
    const seq = ++requestSeqRef.current
    return cartApi
      .getCart()
      .then((nextCart) => {
        if (!isCancelled() && seq === requestSeqRef.current) {
          setCartState({ ownerId: targetCustomerId, cart: nextCart })
        }
      })
      .catch(() => {
        if (!isCancelled() && seq === requestSeqRef.current) {
          setCartState({ ownerId: targetCustomerId, cart: EMPTY_CART })
        }
      })
  }, [])

  const refreshCart = useCallback(async () => {
    if (!customerId) {
      requestSeqRef.current += 1
      setCartState({ ownerId: null, cart: EMPTY_CART })
      return
    }
    setLoading(true)
    try {
      await syncCart(customerId, () => false)
    } finally {
      setLoading(false)
    }
  }, [customerId, syncCart])

  useEffect(() => {
    if (!customerId) {
      requestSeqRef.current += 1
      return
    }
    let cancelled = false
    void syncCart(customerId, () => cancelled)
    return () => {
      cancelled = true
    }
  }, [customerId, syncCart])

  const runMutation = useCallback(
    async (mutation: () => Promise<Cart>) => {
      const seq = ++requestSeqRef.current
      const updated = await mutation()
      if (seq === requestSeqRef.current) {
        setCartState({ ownerId: customerId, cart: updated })
      }
    },
    [customerId],
  )

  const addToCart = useCallback(
    (productId: number, quantity = 1) => runMutation(() => cartApi.addItem(productId, quantity)),
    [runMutation],
  )

  const updateQuantity = useCallback(
    (itemId: number, quantity: number) => runMutation(() => cartApi.updateItem(itemId, quantity)),
    [runMutation],
  )

  const removeItem = useCallback(
    (itemId: number) => runMutation(() => cartApi.removeItem(itemId)),
    [runMutation],
  )

  const clearCart = useCallback(async () => {
    const seq = ++requestSeqRef.current
    await cartApi.clearCart()
    if (seq === requestSeqRef.current) {
      setCartState({ ownerId: customerId, cart: EMPTY_CART })
    }
  }, [customerId])

  const activeCart = customerId && cartState.ownerId === customerId ? cartState.cart : EMPTY_CART
  const isInitialSync = Boolean(customerId && cartState.ownerId !== customerId)

  return (
    <CartContext.Provider
      value={{
        cart: activeCart,
        loading: customerId ? loading || isInitialSync : false,
        itemCount: activeCart.totalItems,
        refreshCart,
        addToCart,
        updateQuantity,
        removeItem,
        clearCart,
      }}
    >
      {children}
    </CartContext.Provider>
  )
}
