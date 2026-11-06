import { Navigate, useLocation } from 'react-router'
import type { ReactNode } from 'react'
import { useAuth } from './useAuth'

export function RequireAnalyst({ children }: { children: ReactNode }) {
  const { isLoading, user } = useAuth()
  const location = useLocation()
  if (isLoading) return <main className="page"><p>Validando sessão…</p></main>
  if (!user) return <Navigate to="/login" replace state={{ from: `${location.pathname}${location.search}${location.hash}` }} />
  if (user.role !== 'ANALYST' && user.role !== 'ADMIN') return <Navigate to="/" replace />
  return children
}
