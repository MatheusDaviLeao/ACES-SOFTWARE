import { Navigate } from 'react-router'
import type { ReactNode } from 'react'
import { useAuth } from './useAuth'

export function RequireAdmin({ children }: { children: ReactNode }) {
  const { user, isLoading } = useAuth()
  if (isLoading) return <main className="page"><p>Verificando acesso…</p></main>
  if (!user || user.role !== 'ADMIN') return <Navigate to="/" replace />
  return <>{children}</>
}
