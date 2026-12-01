import apiClient from './client'
import type { ApiResponse, CheckoutPayload, Order, OrderStatus } from '../types'

export const orderApi = {
  async checkout(payload: CheckoutPayload): Promise<Order[]> {
    const { data } = await apiClient.post<ApiResponse<Order[]>>('/orders/checkout', payload)
    return data.data
  },

  async getMyOrders(): Promise<Order[]> {
    const { data } = await apiClient.get<ApiResponse<Order[]>>('/orders/my')
    return data.data
  },

  async getOrderById(id: number): Promise<Order> {
    const { data } = await apiClient.get<ApiResponse<Order>>(`/orders/${id}`)
    return data.data
  },

  async cancelOrder(id: number): Promise<Order> {
    const { data } = await apiClient.patch<ApiResponse<Order>>(`/orders/${id}/cancel`)
    return data.data
  },

  async getFarmerOrders(): Promise<Order[]> {
    const { data } = await apiClient.get<ApiResponse<Order[]>>('/farmer/orders')
    return data.data
  },

  async updateFarmerOrderStatus(id: number, status: OrderStatus): Promise<Order> {
    const { data } = await apiClient.patch<ApiResponse<Order>>(`/farmer/orders/${id}/status`, { status })
    return data.data
  },
}
