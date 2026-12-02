import apiClient from './client'
import type { ApiResponse, Category, Product, ProductPayload } from '../types'

export const catalogApi = {
  async getCategories(): Promise<Category[]> {
    const { data } = await apiClient.get<ApiResponse<Category[]>>('/categories')
    return data.data
  },

  async getProducts(params?: {
    search?: string
    categoryId?: number | null
    inStockOnly?: boolean
  }): Promise<Product[]> {
    const query: Record<string, string | number | boolean> = {}
    if (params?.search?.trim()) query.search = params.search.trim()
    if (params?.categoryId) query.categoryId = params.categoryId
    if (params?.inStockOnly) query.inStockOnly = true

    const { data } = await apiClient.get<ApiResponse<Product[]>>('/products', { params: query })
    return data.data
  },

  async getProductById(id: number): Promise<Product> {
    const { data } = await apiClient.get<ApiResponse<Product>>(`/products/${id}`)
    return data.data
  },

  async getFarmerProducts(): Promise<Product[]> {
    const { data } = await apiClient.get<ApiResponse<Product[]>>('/farmer/products')
    return data.data
  },

  async createProduct(payload: ProductPayload): Promise<Product> {
    const { data } = await apiClient.post<ApiResponse<Product>>('/farmer/products', payload)
    return data.data
  },

  async uploadProductImage(file: File): Promise<string> {
    const formData = new FormData()
    formData.append('file', file)
    const { data } = await apiClient.post<ApiResponse<{ imageUrl: string }>>(
      '/farmer/products/image',
      formData,
    )
    return data.data.imageUrl
  },

  async updateProduct(id: number, payload: ProductPayload): Promise<Product> {
    const { data } = await apiClient.put<ApiResponse<Product>>(`/farmer/products/${id}`, payload)
    return data.data
  },

  async deleteProduct(id: number): Promise<void> {
    await apiClient.delete(`/farmer/products/${id}`)
  },
}
