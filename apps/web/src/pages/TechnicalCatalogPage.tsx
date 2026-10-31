import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { getTechnicalEstablishments } from '../services/api'
import { useAuth } from '../auth/useAuth'
import { formatDateTime } from '../utils/formatting'

export function TechnicalCatalogPage() {
  const { token, user, logout } = useAuth()
  const places = useQuery({ queryKey: ['technical-establishments'], queryFn: () => getTechnicalEstablishments(token!), enabled: Boolean(token) })
  return <main className="page technical-page">
    <nav className="top-nav"><Link to="/">← Aplicativo</Link><span>{user?.displayName} · <button className="text-button" onClick={logout}>Sair</button></span></nav>
    <div className="technical-header"><div><p className="eyebrow">Painel técnico</p><h1>Locais monitorados</h1><p className="intro">Selecione um local para consultar dispositivos e sessões acústicas. Estrelas e relatos da comunidade não influenciam estes dados.</p></div><Link className="link-button" to="/dashboard/demo">Abrir simulador</Link></div>
    {places.isPending && <p>Carregando locais monitorados…</p>}
    {places.isError && <p className="error">{places.error.message}</p>}
    {places.data?.length === 0 && <section className="empty-state"><h2>Nenhum local monitorado</h2><p>Um administrador precisa vincular ao menos um dispositivo a um local.</p></section>}
    <section className="technical-place-grid">{places.data?.map((place) => <Link key={place.id} to={`/dashboard/locais/${place.id}`} className="technical-place-card"><p className="section-label">{place.category ?? 'Local monitorado'}</p><h2>{place.name}</h2>{place.address && <p>{place.address}</p>}<dl><div><dt>Dispositivos</dt><dd>{place.deviceCount}</dd></div><div><dt>Última medição</dt><dd>{formatDateTime(place.lastMeasurementAt)}</dd></div></dl></Link>)}</section>
  </main>
}

