import { create } from 'zustand'
import { persist, createJSONStorage } from 'zustand/middleware'
import { authApi } from '@/api/authApi'

export interface User {
  id: number
  username: string
  clinicId: number
  permissions: string[]
}

export interface AuthState {
  user: User | null
  accessToken: string | null
  refreshToken: string | null
  isAuthenticated: boolean
  isLoading: boolean
  error: string | null

  login: (username: string, password: string) => Promise<void>
  logout: () => Promise<void>
  refreshAccessToken: () => Promise<boolean>
  initializeAuth: () => Promise<void>
  clearError: () => void
  setTokens: (accessToken: string, refreshToken: string) => void
  setUser: (user: User) => void
}

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api/v1'

export const useAuthStore = create<AuthState>()(
  persist(
    (set, get) => ({
      user: null,
      accessToken: null,
      refreshToken: null,
      isAuthenticated: false,
      isLoading: false,
      error: null,

      clearError: () => set({ error: null }),

      setTokens: (accessToken: string, refreshToken: string) => {
        set({ accessToken, refreshToken, isAuthenticated: true })
      },

      setUser: (user: User) => {
        set({ user, isAuthenticated: true })
      },

      login: async (username: string, password: string) => {
        set({ isLoading: true, error: null })
        try {
          const response = await authApi.login(username, password)
          const { accessToken, refreshToken, expiresIn, user } = response.data

          // Store tokens
          localStorage.setItem('access_token', accessToken)
          localStorage.setItem('refresh_token', refreshToken)
          localStorage.setItem('token_expires_at', String(Date.now() + expiresIn * 1000))

          set({
            accessToken,
            refreshToken,
            user,
            isAuthenticated: true,
            isLoading: false,
            error: null,
          })
        } catch (error: any) {
          const message = error.response?.data?.detail || error.message || 'Login failed'
          set({ isLoading: false, error: message, isAuthenticated: false })
          throw error
        }
      },

      logout: async () => {
        const { refreshToken } = get()
        set({ isLoading: true })
        try {
          if (refreshToken) {
            await authApi.logout(refreshToken)
          }
        } catch (error) {
          // Ignore logout errors, clear local state anyway
          console.warn('Logout API call failed:', error)
        } finally {
          localStorage.removeItem('access_token')
          localStorage.removeItem('refresh_token')
          localStorage.removeItem('token_expires_at')
          set({
            user: null,
            accessToken: null,
            refreshToken: null,
            isAuthenticated: false,
            isLoading: false,
            error: null,
          })
        }
      },

      refreshAccessToken: async () => {
        const { refreshToken } = get()
        if (!refreshToken) return false

        try {
          const response = await authApi.refresh(refreshToken)
          const { accessToken, refreshToken: newRefreshToken, expiresIn, user } = response.data

          localStorage.setItem('access_token', accessToken)
          localStorage.setItem('refresh_token', newRefreshToken)
          localStorage.setItem('token_expires_at', String(Date.now() + expiresIn * 1000))

          set({
            accessToken,
            refreshToken: newRefreshToken,
            user,
            isAuthenticated: true,
          })
          return true
        } catch (error) {
          // Refresh failed, clear auth state
          localStorage.removeItem('access_token')
          localStorage.removeItem('refresh_token')
          localStorage.removeItem('token_expires_at')
          set({
            user: null,
            accessToken: null,
            refreshToken: null,
            isAuthenticated: false,
          })
          return false
        }
      },

      initializeAuth: async () => {
        const accessToken = localStorage.getItem('access_token')
        const refreshToken = localStorage.getItem('refresh_token')
        const expiresAt = localStorage.getItem('token_expires_at')

        if (!accessToken || !refreshToken) {
          set({ isAuthenticated: false, isLoading: false })
          return
        }

        // Seed store with tokens from localStorage so refreshAccessToken can read them
        set({ accessToken, refreshToken })

        // Check if token is expired
        if (expiresAt && Date.now() > parseInt(expiresAt)) {
          // Try to refresh
          const refreshed = await get().refreshAccessToken()
          if (!refreshed) {
            set({ isAuthenticated: false, isLoading: false })
          }
          return
        }

        // Token seems valid, try to get user info
        try {
          const response = await authApi.me(accessToken)
          set({
            accessToken,
            refreshToken,
            user: response.data,
            isAuthenticated: true,
            isLoading: false,
          })
        } catch (error) {
          // Try to refresh if me fails
          const refreshed = await get().refreshAccessToken()
          if (!refreshed) {
            set({ isAuthenticated: false, isLoading: false })
          }
        }
      },
    }),
    {
      name: 'auth-storage',
      storage: createJSONStorage(() => localStorage),
      partialize: (state) => ({
        user: state.user,
        accessToken: state.accessToken,
        refreshToken: state.refreshToken,
        isAuthenticated: state.isAuthenticated,
      }),
    }
  )
)

// Axios interceptor for adding auth header
import axios from 'axios'

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
})

apiClient.interceptors.request.use((config) => {
  const { accessToken } = useAuthStore.getState()
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`
  }
  return config
})

let isRefreshing = false
let failedQueue: Array<{
  resolve: (value: any) => void
  reject: (reason: any) => void
}> = []

const processQueue = (error: any, token: string | null = null) => {
  failedQueue.forEach((prom) => {
    if (error) {
      prom.reject(error)
    } else {
      prom.resolve(token)
    }
  })
  failedQueue = []
}

apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config

    if (error.response?.status === 401 && !originalRequest._retry) {
      if (isRefreshing) {
        return new Promise((resolve, reject) => {
          failedQueue.push({ resolve, reject })
        })
          .then((token) => {
            originalRequest.headers.Authorization = `Bearer ${token}`
            return apiClient(originalRequest)
          })
          .catch((err) => Promise.reject(err))
      }

      originalRequest._retry = true
      isRefreshing = true

      const { refreshAccessToken } = useAuthStore.getState()
      const refreshed = await refreshAccessToken()

      if (refreshed) {
        const { accessToken } = useAuthStore.getState()
        processQueue(null, accessToken)
        originalRequest.headers.Authorization = `Bearer ${accessToken}`
        return apiClient(originalRequest)
      } else {
        processQueue(error, null)
        useAuthStore.getState().logout()
        return Promise.reject(error)
      }
    }

    return Promise.reject(error)
  }
)

export { apiClient }