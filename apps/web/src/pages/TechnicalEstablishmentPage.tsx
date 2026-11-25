import { useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router'
import { getTechnicalEstablishments, getTechnicalSessionHistory } from '../services/api'
import { useAuth } from '../auth/useAuth'

export function TechnicalEstablishmentPage() {
  const id = Number(useParams().establishmentId)
  const { token, user, logout } = useAuth()
  const validId = Number.isSafeInteger(id) && id > 0
  const places = useQuery({ queryKey: ['technical-establishments'], queryFn: () => getTechnicalEstablishments(token!), enabled: Boolean(token) })
  const active = useQuery({ queryKey: ['technical-active-sessions', id], queryFn: () => getTechnicalSessionHistory(token!, id, { status: 'ACTIVE', page: 0, size: 10 }), enabled: Boolean(token) && validId, refetchInterval: 5_000, refetchIntervalInBackground: false })
  const place = places.data?.find((candidate) => candidate.id === id)
  if (!validId) return <main className="page"><p>Local técnico inválido.</p><Link to="/dashboard">Voltar ao painel</Link></main>
  const activeCount = active.data?.totalElements ?? 0
  return <main className="page technical-page">
    <nav className="top-nav"><Link to="/dashboard">← Locais monitorados</Link><span>{user?.displayName} · <button className="text-button" onClick={logout}>Sair</button></span></nav>
    <p className="eyebrow">Painel técnico</p><h1>{place?.name ?? 'Local monitorado'}</h1>{place?.address && <p className="intro">{place.address}</p>}
    <div className="monitoring-actions technical-primary-actions"><Link className="link-button" to={`/dashboard/locais/${id}/ao-vivo`}>{activeCount > 0 ? `Abrir captura atual (${activeCount})` : 'Abrir captura atual'}</Link><Link className="link-button secondary-link" to={`/dashboard/locais/${id}/historico`}>Abrir histórico</Link></div>
  </main>
}
