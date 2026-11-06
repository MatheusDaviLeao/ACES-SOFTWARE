import { useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router'
import { getTechnicalDevices, getTechnicalEstablishments, getTechnicalSessionHistory } from '../services/api'
import { useAuth } from '../auth/useAuth'
import { formatDateTime } from '../utils/formatting'
import { MonitoringTabs } from '../components/MonitoringTabs'

export function TechnicalEstablishmentPage() {
  const id = Number(useParams().establishmentId)
  const { token, user, logout } = useAuth()
  const validId = Number.isSafeInteger(id) && id > 0
  const places = useQuery({ queryKey: ['technical-establishments'], queryFn: () => getTechnicalEstablishments(token!), enabled: Boolean(token) })
  const devices = useQuery({ queryKey: ['technical-devices', id], queryFn: () => getTechnicalDevices(token!, id), enabled: Boolean(token) && validId, refetchInterval: 5_000, refetchIntervalInBackground: false })
  const active = useQuery({ queryKey: ['technical-active-sessions', id], queryFn: () => getTechnicalSessionHistory(token!, id, { status: 'ACTIVE', page: 0, size: 10 }), enabled: Boolean(token) && validId, refetchInterval: 5_000, refetchIntervalInBackground: false })
  const place = places.data?.find((candidate) => candidate.id === id)
  if (!validId) return <main className="page"><p>Local técnico inválido.</p><Link to="/dashboard">Voltar ao painel</Link></main>
  const activeCount = active.data?.totalElements ?? 0
  return <main className="page technical-page">
    <nav className="top-nav"><Link to="/dashboard">← Locais monitorados</Link><span>{user?.displayName} · <button className="text-button" onClick={logout}>Sair</button></span></nav>
    <p className="eyebrow">Painel técnico</p><h1>{place?.name ?? 'Local monitorado'}</h1>{place?.address && <p className="intro">{place.address}</p>}
    <section className="technical-section"><p className="section-label">Consulta acústica</p><h2>Monitoramento</h2><p>Escolha explicitamente entre a captura atual e o histórico por período.</p><MonitoringTabs establishmentId={id} active="live" /><div className="monitoring-actions"><Link className="link-button" to={`/dashboard/locais/${id}/ao-vivo`}>{activeCount > 0 ? `Abrir captura atual (${activeCount})` : 'Abrir captura atual'}</Link><Link className="link-button secondary-link" to={`/dashboard/locais/${id}/percepcoes`}>Respostas perceptivas</Link></div></section>
    <section className="technical-section"><h2>Dispositivos</h2>{devices.isPending && <p>Carregando dispositivos…</p>}{devices.isError && <p className="error">{devices.error.message}</p>}<div className="device-list">{devices.data?.map((device) => <article key={device.id} className="device-card"><div><strong>{device.displayName}</strong><p>{device.hardwareVersion}</p></div><div><span className={`device-status ${device.status.toLowerCase()}`}>{deviceStatusLabel(device.status)}</span><small>Última medição: {formatDateTime(device.lastMeasurementAt)}</small></div></article>)}</div></section>
  </main>
}

function deviceStatusLabel(status: string) { return ({ ACTIVE: 'Ativo', INACTIVE: 'Inativo', ERROR: 'Erro' })[status] ?? status }
