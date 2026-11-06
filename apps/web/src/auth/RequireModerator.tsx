import { Navigate, useLocation } from 'react-router'
import type { ReactNode } from 'react'
import { useAuth } from './useAuth'

export function RequireModerator({ children }: { children: ReactNode }) {
  const { user, isLoading } = useAuth()
  const location = useLocation()
  if (isLoading) return <main className="page"><p>Verificando acesso…</p></main>
  if (!user) return <Navigate to="/login" replace state={{ from: `${location.pathname}${location.search}${location.hash}` }} />
  if (!['MODERATOR', 'ADMIN'].includes(user.role)) return <Navigate to="/" replace />
  return <>{children}</>
}
