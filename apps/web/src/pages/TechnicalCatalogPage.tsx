import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { getTechnicalEstablishments } from '../services/api'
import { useAuth } from '../auth/useAuth'
import { formatDateTime } from '../utils/formatting'

export function TechnicalCatalogPage() {
  const { token, user, logout } = useAuth()
  const places = useQuery({ queryKey: ['technical-establishments'], queryFn: () => getTechnicalEstablishments(token!), enabled: Boolean(token) })
  return <main className="page technical-page catalog-page">
    <nav className="top-nav"><Link to="/">← Aplicativo</Link><span>{user?.displayName} · <button className="text-button" onClick={logout}>Sair</button></span></nav>
    <header className="technical-header page-heading"><div><p className="eyebrow">Painel técnico</p><h1>Locais monitorados</h1><p className="intro">Selecione um local para consultar as medições acústicas.</p></div><div className="monitoring-actions"><Link className="link-button" to="/dashboard/demo">Abrir simulador</Link>{user?.role === 'ADMIN' && <Link className="link-button secondary-link" to="/dashboard/simulacao">Vídeo simulado</Link>}</div></header>
    {places.isPending && <p>Carregando locais monitorados…</p>}
    {places.isError && <p className="error">{places.error.message}</p>}
    {places.data?.length === 0 && <section className="empty-state"><h2>Nenhum local monitorado</h2><p>Um administrador precisa vincular ao menos um dispositivo a um local.</p></section>}
    <section className="technical-place-grid place-list" aria-label="Locais monitorados">{places.data?.map((place) => <Link key={place.id} to={`/dashboard/locais/${place.id}`} className="technical-place-card" aria-label={`Abrir dados acústicos de ${place.name}`}>
      <div className="place-card-heading"><p className="section-label">{place.category ?? 'Local monitorado'}</p><span className="place-card-action" aria-hidden="true">Abrir painel →</span></div>
      <h2>{place.name}</h2>{place.address && <p>{place.address}</p>}
      <dl><div><dt>Dispositivos vinculados</dt><dd>{place.deviceCount}</dd></div><div><dt>Última medição</dt><dd>{formatDateTime(place.lastMeasurementAt)}</dd></div></dl>
    </Link>)}</section>
  </main>
}

