import axios from 'axios'
import { useCallback, useEffect, useRef, useState, type ReactNode } from 'react'
import { authApi } from '../api'
import { clearStoredAuth, TOKEN_STORAGE_KEY, UNAUTHORIZED_EVENT, USER_STORAGE_KEY } from '../api/client'
import type { LoginPayload, RegisterPayload, UpdateProfilePayload, User } from '../types'
import { AuthContext } from './useAuth'

function readStoredUser(): User | null {
  try {
    const raw = localStorage.getItem(USER_STORAGE_KEY)
    return raw ? (JSON.parse(raw) as User) : null
  } catch {
    return null
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(() => localStorage.getItem(TOKEN_STORAGE_KEY))
  const [user, setUser] = useState<User | null>(() => readStoredUser())
  const [loading, setLoading] = useState<boolean>(() => Boolean(localStorage.getItem(TOKEN_STORAGE_KEY)))
  const sessionEpochRef = useRef(0)

  const clearSession = useCallback(() => {
    sessionEpochRef.current += 1
    clearStoredAuth()
    setToken(null)
    setUser(null)
    setLoading(false)
  }, [])

  const persistSession = useCallback((nextToken: string, nextUser: User) => {
    sessionEpochRef.current += 1
    localStorage.setItem(TOKEN_STORAGE_KEY, nextToken)
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(nextUser))
    setToken(nextToken)
    setUser(nextUser)
    setLoading(false)
  }, [])

  const syncProfile = useCallback(
    (isCancelled: () => boolean) => {
      const activeToken = localStorage.getItem(TOKEN_STORAGE_KEY)
      if (!activeToken) return Promise.resolve()
      const epoch = sessionEpochRef.current
      return authApi
        .getMyProfile()
        .then((profile) => {
          if (!isCancelled() && epoch === sessionEpochRef.current) {
            localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(profile))
            setUser(profile)
          }
        })
        .catch((err) => {
          if (!isCancelled() && epoch === sessionEpochRef.current) {
            if (axios.isAxiosError(err) && err.response?.status === 401) {
              clearSession()
            }
          }
        })
        .finally(() => {
          if (!isCancelled() && epoch === sessionEpochRef.current) {
            setLoading(false)
          }
        })
    },
    [clearSession],
  )

  const refreshProfile = useCallback(async () => {
    await syncProfile(() => false)
  }, [syncProfile])

  useEffect(() => {
    let cancelled = false
    void syncProfile(() => cancelled)
    return () => {
      cancelled = true
    }
  }, [syncProfile])

  useEffect(() => {
    const onUnauthorized = () => clearSession()
    window.addEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
    return () => window.removeEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
  }, [clearSession])

  const login = useCallback(
    async (payload: LoginPayload): Promise<User> => {
      const response = await authApi.login(payload)
      persistSession(response.token, response.user)
      return response.user
    },
    [persistSession],
  )

  const register = useCallback(
    async (payload: RegisterPayload): Promise<User> => {
      const response = await authApi.register(payload)
      persistSession(response.token, response.user)
      return response.user
    },
    [persistSession],
  )

  const updateProfile = useCallback(async (payload: UpdateProfilePayload): Promise<User> => {
    const epoch = sessionEpochRef.current
    const updated = await authApi.updateMyProfile(payload)
    if (epoch === sessionEpochRef.current) {
      localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(updated))
      setUser(updated)
    }
    return updated
  }, [])

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        loading,
        isAuthenticated: Boolean(token && user),
        login,
        register,
        logout: clearSession,
        updateProfile,
        refreshProfile,
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}
