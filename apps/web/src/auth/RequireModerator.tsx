import { Navigate } from 'react-router'
import type { ReactNode } from 'react'
import { useAuth } from './useAuth'

export function RequireModerator({ children }: { children: ReactNode }) {
  const { user, isLoading } = useAuth()
  if (isLoading) return <main className="page"><p>Verificando acesso…</p></main>
  if (!user) return <Navigate to="/login" replace />
  if (!['MODERATOR', 'ADMIN'].includes(user.role)) return <Navigate to="/" replace />
  return <>{children}</>
}
