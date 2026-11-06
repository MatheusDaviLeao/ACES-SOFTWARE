import { useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router'
import { DashboardPage } from './DashboardPage'
import { getTechnicalSessionHistory } from '../services/api'
import { useAuth } from '../auth/useAuth'
import { MonitoringTabs } from '../components/MonitoringTabs'

export function LiveAcquisitionPage() {
  const establishmentId = Number(useParams().establishmentId)
  const { token } = useAuth()
  const validId = Number.isSafeInteger(establishmentId) && establishmentId > 0
  const active = useQuery({
    queryKey: ['technical-live-session', establishmentId],
    queryFn: () => getTechnicalSessionHistory(token!, establishmentId, { status: 'ACTIVE', page: 0, size: 10 }),
    enabled: Boolean(token) && validId,
    refetchInterval: 5_000,
    refetchIntervalInBackground: false,
  })
  if (!validId) return <main className="page"><p>Local técnico inválido.</p><Link to="/dashboard">Voltar ao painel</Link></main>
  if (active.isPending) return <main className="page"><Link to={`/dashboard/locais/${establishmentId}`}>← Local monitorado</Link><MonitoringTabs establishmentId={establishmentId} active="live" /><p>Procurando captura ativa…</p></main>
  if (active.isError) return <main className="page"><Link to={`/dashboard/locais/${establishmentId}`}>← Local monitorado</Link><MonitoringTabs establishmentId={establishmentId} active="live" /><p className="error">{active.error.message}</p></main>
  const session = active.data?.content[0]
  if (!session) return <main className="page"><Link to={`/dashboard/locais/${establishmentId}`}>← Local monitorado</Link><MonitoringTabs establishmentId={establishmentId} active="live" /><h1>Nenhuma captura ativa</h1><p className="intro">Quando o dispositivo enviar áudio, a sessão aparecerá aqui automaticamente.</p></main>
  return <DashboardPage key={session.id} readOnlySessionId={session.id} initialWindowMinutes={2} monitoringEstablishmentId={establishmentId} backTo={`/dashboard/locais/${establishmentId}`} />
}
