import { apiClient } from '@/stores/authStore'

export interface LoginRequest {
  username: string
  password: string
}

export interface LoginResponse {
  accessToken: string
  refreshToken: string
  expiresIn: number
  tokenType: string
  user: {
    id: number
    username: string
    clinicId: number
    permissions: string[]
  }
}

export interface RefreshTokenRequest {
  refreshToken: string
}

export interface RefreshTokenResponse {
  accessToken: string
  refreshToken: string
  expiresIn: number
  tokenType: string
  user: {
    id: number
    username: string
    clinicId: number
    permissions: string[]
  }
}

export interface UserInfo {
  id: number
  username: string
  clinicId: number
  permissions: string[]
}

export const authApi = {
  login: async (username: string, password: string) => {
    const response = await apiClient.post<LoginResponse>('/auth/login', { username, password })
    return response
  },

  refresh: async (refreshToken: string) => {
    const response = await apiClient.post<RefreshTokenResponse>('/auth/refresh', { refreshToken })
    return response
  },

  logout: async (refreshToken: string) => {
    const response = await apiClient.post('/auth/logout', { refreshToken })
    return response
  },

  me: async (accessToken?: string) => {
    const config = accessToken ? { headers: { Authorization: `Bearer ${accessToken}` } } : {}
    const response = await apiClient.get<UserInfo>('/auth/me', config)
    return response
  },
}