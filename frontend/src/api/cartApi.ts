import apiClient from './client'
import type { ApiResponse, Cart } from '../types'

export const cartApi = {
  async getCart(): Promise<Cart> {
    const { data } = await apiClient.get<ApiResponse<Cart>>('/cart')
    return data.data
  },

  async addItem(productId: number, quantity: number): Promise<Cart> {
    const { data } = await apiClient.post<ApiResponse<Cart>>('/cart/items', { productId, quantity })
    return data.data
  },

  async updateItem(itemId: number, quantity: number): Promise<Cart> {
    const { data } = await apiClient.put<ApiResponse<Cart>>(`/cart/items/${itemId}`, { quantity })
    return data.data
  },

  async removeItem(itemId: number): Promise<Cart> {
    const { data } = await apiClient.delete<ApiResponse<Cart>>(`/cart/items/${itemId}`)
    return data.data
  },

  async clearCart(): Promise<void> {
    await apiClient.delete('/cart')
  },
}
