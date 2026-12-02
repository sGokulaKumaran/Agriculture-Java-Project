import axios from 'axios'
import type { ApiResponse } from '../types'

export const TOKEN_STORAGE_KEY = 'vayalhub_token'
export const USER_STORAGE_KEY = 'vayalhub_user'
export const UNAUTHORIZED_EVENT = 'vayalhub:unauthorized'

export function clearStoredAuth(): void {
  localStorage.removeItem(TOKEN_STORAGE_KEY)
  localStorage.removeItem(USER_STORAGE_KEY)
}

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api').replace(/\/+$/, '')
export const BACKEND_ORIGIN = API_BASE_URL.replace(/\/api$/, '')

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
})

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_STORAGE_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  if (config.data instanceof FormData && config.headers) {
    config.headers.delete('Content-Type')
  }
  return config
})

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      const requestUrl = error.config?.url || ''
      if (!requestUrl.includes('/auth/login') && !requestUrl.includes('/auth/register')) {
        const sentAuth = error.config?.headers?.Authorization
        const currentToken = localStorage.getItem(TOKEN_STORAGE_KEY)
        if (!currentToken || sentAuth === `Bearer ${currentToken}`) {
          clearStoredAuth()
          window.dispatchEvent(new CustomEvent(UNAUTHORIZED_EVENT))
        }
      }
    }
    return Promise.reject(error)
  },
)

export function extractErrorMessage(error: unknown, fallback = 'Something went wrong'): string {
  if (axios.isAxiosError<ApiResponse<unknown>>(error)) {
    const payload = error.response?.data
    if (payload?.fieldErrors) {
      const firstFieldMsg = Object.values(payload.fieldErrors)[0]
      if (firstFieldMsg) {
        return firstFieldMsg
      }
    }
    if (payload?.message) {
      return payload.message
    }
    if (error.message) {
      return error.message
    }
  }
  if (error instanceof Error) {
    return error.message
  }
  return fallback
}

export default apiClient
