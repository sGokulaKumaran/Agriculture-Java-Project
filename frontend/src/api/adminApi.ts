import apiClient from './client'
import type { AdminStats, ApiResponse, Category, Order, OrderStatus, Product, User } from '../types'

export const adminApi = {
  async getStats(): Promise<AdminStats> {
    const { data } = await apiClient.get<ApiResponse<AdminStats>>('/admin/stats')
    return data.data
  },

  async getUsers(): Promise<User[]> {
    const { data } = await apiClient.get<ApiResponse<User[]>>('/admin/users')
    return data.data
  },

  async updateUserStatus(id: number, active: boolean): Promise<User> {
    const { data } = await apiClient.patch<ApiResponse<User>>(`/admin/users/${id}/status`, { active })
    return data.data
  },

  async createCategory(payload: { name: string; description?: string }): Promise<Category> {
    const { data } = await apiClient.post<ApiResponse<Category>>('/admin/categories', payload)
    return data.data
  },

  async updateCategory(id: number, payload: { name: string; description?: string }): Promise<Category> {
    const { data } = await apiClient.put<ApiResponse<Category>>(`/admin/categories/${id}`, payload)
    return data.data
  },

  async deleteCategory(id: number): Promise<void> {
    await apiClient.delete(`/admin/categories/${id}`)
  },

  async getProducts(): Promise<Product[]> {
    const { data } = await apiClient.get<ApiResponse<Product[]>>('/admin/products')
    return data.data
  },

  async updateProductAvailability(id: number, available: boolean): Promise<Product> {
    const { data } = await apiClient.patch<ApiResponse<Product>>(`/admin/products/${id}/availability`, { available })
    return data.data
  },

  async deleteProduct(id: number): Promise<void> {
    await apiClient.delete(`/admin/products/${id}`)
  },

  async getOrders(): Promise<Order[]> {
    const { data } = await apiClient.get<ApiResponse<Order[]>>('/admin/orders')
    return data.data
  },

  async updateOrderStatus(id: number, status: OrderStatus): Promise<Order> {
    const { data } = await apiClient.patch<ApiResponse<Order>>(`/admin/orders/${id}/status`, { status })
    return data.data
  },
}
