import apiClient from './client'
import type {
  ApiResponse,
  JwtResponse,
  LoginPayload,
  RegisterPayload,
  UpdateProfilePayload,
  User,
} from '../types'

export const authApi = {
  async register(payload: RegisterPayload): Promise<JwtResponse> {
    const { data } = await apiClient.post<ApiResponse<JwtResponse>>('/auth/register', payload)
    return data.data
  },

  async login(payload: LoginPayload): Promise<JwtResponse> {
    const { data } = await apiClient.post<ApiResponse<JwtResponse>>('/auth/login', payload)
    return data.data
  },

  async getMyProfile(): Promise<User> {
    const { data } = await apiClient.get<ApiResponse<User>>('/users/me')
    return data.data
  },

  async updateMyProfile(payload: UpdateProfilePayload): Promise<User> {
    const { data } = await apiClient.put<ApiResponse<User>>('/users/me', payload)
    return data.data
  },
}
