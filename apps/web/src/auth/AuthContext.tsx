import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import type { AuthResponse } from '@aces/shared'
import { getCurrentUser, login, register } from '../services/api'
import { AuthContext, type AuthContextValue } from './authContext'

const STORAGE_KEY = 'aces-auth-session'

interface StoredSession extends AuthResponse { }

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<StoredSession | null>(() => readStoredSession())
  const [isLoading, setIsLoading] = useState(Boolean(session))

  const clearSession = useCallback(() => {
    window.localStorage.removeItem(STORAGE_KEY)
    setSession(null)
    setIsLoading(false)
  }, [])

  const saveSession = useCallback((next: AuthResponse) => {
    const stored = next as StoredSession
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(stored))
    setSession(stored)
    setIsLoading(false)
  }, [])

  const token = session?.accessToken
  useEffect(() => {
    if (!token) return
    getCurrentUser(token)
      .then((user) => setSession((current) => current?.accessToken === token ? { ...current, user } : null))
      .catch(() => clearSession())
      .finally(() => setIsLoading(false))
  }, [clearSession, token])

  const value = useMemo<AuthContextValue>(() => ({
    user: session?.user ?? null,
    token: session?.accessToken ?? null,
    isLoading,
    login: async (request) => saveSession(await login(request)),
    register: async (request) => saveSession(await register(request)),
    logout: clearSession,
  }), [clearSession, isLoading, saveSession, session])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

function readStoredSession(): StoredSession | null {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY)
    if (!raw) return null
    const session = JSON.parse(raw) as StoredSession
    return new Date(session.expiresAt).getTime() > Date.now() ? session : null
  } catch {
    return null
  }
}
