import { Link } from 'react-router'

export function MonitoringTabs({ establishmentId, active }: { establishmentId: number, active: 'live' | 'history' }) {
  return <nav className="monitoring-tabs" aria-label="Monitoramento acústico">
    <Link className={active === 'live' ? 'active' : ''} to={`/dashboard/locais/${establishmentId}/ao-vivo`}>Captura atual</Link>
    <Link className={active === 'history' ? 'active' : ''} to={`/dashboard/locais/${establishmentId}/historico`}>Histórico</Link>
  </nav>
}
