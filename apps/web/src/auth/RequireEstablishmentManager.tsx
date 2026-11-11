import { Navigate, useLocation } from 'react-router'
import type { ReactNode } from 'react'
import { useAuth } from './useAuth'

export function RequireEstablishmentManager({ children }: { children: ReactNode }) {
  const { isLoading, user } = useAuth()
  const location = useLocation()
  if (isLoading) return <main className="page"><p>Verificando acesso…</p></main>
  if (!user) return <Navigate to="/login" replace state={{ from: `${location.pathname}${location.search}${location.hash}` }} />
  if (user.role !== 'ESTABLISHMENT_MANAGER' || !user.establishmentId) return <Navigate to="/" replace />
  return <>{children}</>
}
