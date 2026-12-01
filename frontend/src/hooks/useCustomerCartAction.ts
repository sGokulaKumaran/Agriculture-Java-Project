import { useCallback } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { extractErrorMessage } from '../api'
import { useAuth } from '../context/useAuth'
import { useCart } from '../context/useCart'
import { useToast } from '../context/useToast'
import type { Product } from '../types'

export function useCustomerCartAction() {
  const { user, isAuthenticated } = useAuth()
  const { cart, addToCart } = useCart()
  const { showToast } = useToast()
  const navigate = useNavigate()
  const location = useLocation()

  const getInCartQuantity = useCallback(
    (productId: number): number => cart.items.find((item) => item.productId === productId)?.quantity ?? 0,
    [cart.items],
  )

  const getRemainingAddable = useCallback(
    (product: Pick<Product, 'id' | 'available' | 'availableQuantity'>): number => {
      if (!product.available || product.availableQuantity <= 0) return 0
      return Math.max(0, product.availableQuantity - getInCartQuantity(product.id))
    },
    [getInCartQuantity],
  )

  const addProductToCart = useCallback(
    async (product: Product, quantity: number, redirectToCart = false): Promise<boolean> => {
      if (!isAuthenticated) {
        navigate('/login', { state: { from: location } })
        return false
      }
      if (user?.role !== 'CUSTOMER') {
        showToast('Switch to a Customer account to place orders.', 'info')
        return false
      }
      const remaining = getRemainingAddable(product)
      if (remaining <= 0) {
        showToast(`You already have all available ${product.name} in your cart.`, 'info')
        return false
      }
      if (quantity > remaining) {
        showToast(`Only ${remaining} more ${product.unit} can be added to your cart.`, 'error')
        return false
      }

      try {
        await addToCart(product.id, quantity)
        showToast(`Added ${quantity} ${product.unit} of ${product.name} to cart`, 'success')
        if (redirectToCart) {
          navigate('/cart')
        }
        return true
      } catch (err) {
        showToast(extractErrorMessage(err, 'Could not add product to cart'), 'error')
        return false
      }
    },
    [addToCart, getRemainingAddable, isAuthenticated, location, navigate, showToast, user?.role],
  )

  return { getInCartQuantity, getRemainingAddable, addProductToCart }
}
