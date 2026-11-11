import { useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router'
import { useState } from 'react'
import { CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { getAcousticHistory, getTechnicalSessionHistory } from '../services/api'
import { useAuth } from '../auth/useAuth'
import { formatDateTime } from '../utils/formatting'
import { MonitoringTabs } from '../components/MonitoringTabs'

const PERIODS = [10, 30, 60, 180, 360, 720, 1_440, 2_880, 10_080] as const

export function AcousticHistoryPage() {
  const establishmentId = Number(useParams().establishmentId)
  const { token, user, logout } = useAuth()
  const [minutes, setMinutes] = useState<number>(60)
  const [endAt, setEndAt] = useState(() => new Date().toISOString())
  const validId = Number.isSafeInteger(establishmentId) && establishmentId > 0
  const from = new Date(new Date(endAt).getTime() - minutes * 60_000).toISOString()
  const history = useQuery({
    queryKey: ['acoustic-history', establishmentId, from, endAt],
    queryFn: () => getAcousticHistory(token!, establishmentId, from, endAt),
    enabled: Boolean(token) && validId,
  })
  const sessions = useQuery({
    queryKey: ['historical-sessions', establishmentId, from, endAt],
    queryFn: () => getTechnicalSessionHistory(token!, establishmentId, { from, to: endAt, page: 0, size: 20 }),
    enabled: Boolean(token) && validId,
  })
  if (!validId) return <main className="page"><p>Local técnico inválido.</p><Link to="/dashboard">Voltar ao painel</Link></main>
  const data = history.data?.points.map((point) => ({
    ...point,
    time: new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(point.startedAt)),
  })) ?? []
  const totalEvents = data.reduce((total, point) => total + point.abruptEventCount, 0)
  return <main className="page dashboard">
    <nav className="top-nav"><Link to={`/dashboard/locais/${establishmentId}`}>← Local monitorado</Link><span>{user?.displayName} · <button className="text-button" onClick={logout}>Sair</button></span></nav>
    <p className="eyebrow">Histórico acústico</p><h1>Período analisado</h1><p className="intro">Dados agregados por minuto. Esta tela não faz atualização automática.</p>
    <MonitoringTabs establishmentId={establishmentId} active="history" />
    <section className="history-controls"><label>Período<select value={minutes} onChange={(event) => setMinutes(Number(event.target.value))}>{PERIODS.map((period) => <option key={period} value={period}>{periodLabel(period)}</option>)}</select></label><button type="button" onClick={() => setEndAt(new Date().toISOString())}>Atualizar período</button></section>
    {history.isPending && <p>Carregando histórico…</p>}{history.isError && <p className="error">{history.error.message}</p>}
    {history.data && data.length === 0 && <section className="empty-state"><h2>Sem dados no período</h2><p>As capturas futuras serão agregadas por minuto para aparecerem aqui.</p></section>}
    {data.length > 0 && <><section className="metric-grid"><Metric label="Minutos com dados" value={String(data.length)} detail="Agregados por minuto" /><Metric label="Eventos abruptos" value={String(totalEvents)} detail="No período escolhido" /><Metric label="Janelas processadas" value={String(data.reduce((total, point) => total + point.windowCount, 0))} detail="PCM resumido no backend" /><Metric label="Último RMS médio" value={formatDbfs(data.at(-1)?.averageRmsDbfs)} detail="Último minuto disponível" /></section>
      <section className="chart-card"><div className="section-heading"><div><p className="section-label">Intensidade no período</p><h2>RMS médio e pico máximo por minuto</h2></div><p>{periodLabel(minutes)} encerrados em {formatDateTime(endAt)}.</p></div><ResponsiveContainer width="100%" height={320}><LineChart data={data} margin={{ top: 8, right: 20, left: 6, bottom: 4 }}><CartesianGrid strokeDasharray="3 3" /><XAxis dataKey="time" minTickGap={42} /><YAxis unit=" dBFS" domain={['auto', 'auto']} /><Tooltip formatter={(value) => typeof value === 'number' ? `${value.toFixed(2)} dBFS` : 'Sem dado'} /><Line type="monotone" dataKey="averageRmsDbfs" name="RMS médio" stroke="var(--chart-rms)" strokeWidth={2.5} connectNulls isAnimationActive={false} /><Line type="monotone" dataKey="maxPeakDbfs" name="Pico" stroke="var(--chart-peak)" strokeWidth={2.5} connectNulls isAnimationActive={false} /></LineChart></ResponsiveContainer></section>
      <section className="chart-card"><div className="section-heading"><div><p className="section-label">Ocorrências</p><h2>Eventos abruptos por minuto</h2></div><p>Contagem agregada; não é uma avaliação de conforto.</p></div><ResponsiveContainer width="100%" height={260}><LineChart data={data} margin={{ top: 8, right: 20, left: 6, bottom: 4 }}><CartesianGrid strokeDasharray="3 3" /><XAxis dataKey="time" minTickGap={42} /><YAxis allowDecimals={false} /><Tooltip /><Line type="stepAfter" dataKey="abruptEventCount" name="Eventos" stroke="var(--chart-variation)" strokeWidth={2.5} isAnimationActive={false} /></LineChart></ResponsiveContainer></section></>}
    <section className="technical-section"><div className="section-heading"><div><p className="section-label">Sessões incluídas</p><h2>Capturas iniciadas no período</h2></div><p>O gráfico combina os dados dos dispositivos deste local.</p></div>{sessions.isPending && <p>Carregando sessões…</p>}{sessions.isError && <p className="error">{sessions.error.message}</p>}<div className="session-list">{sessions.data?.content.map((session) => <Link className="session-row" to={`/dashboard/sessoes/${session.id}?establishmentId=${establishmentId}`} key={session.id}><div><strong>Sessão #{session.id}</strong><p>{session.deviceDisplayName} · {formatDateTime(session.startedAt)}</p></div><div><span className={`session-status ${session.status.toLowerCase()}`}>{session.status === 'ACTIVE' ? 'Ativa' : 'Concluída'}</span><small>{session.windowCount} janelas</small></div></Link>)}</div></section>
  </main>
}

function Metric({ label, value, detail }: { label: string, value: string, detail: string }) { return <article className="metric-card"><p>{label}</p><strong>{value}</strong><span>{detail}</span></article> }
function formatDbfs(value: number | null | undefined) { return value === null || value === undefined ? 'Silêncio digital' : `${value.toFixed(2)} dBFS` }
function periodLabel(minutes: number) { if (minutes < 60) return `Últimos ${minutes} minutos`; if (minutes < 1_440) return `Últimas ${minutes / 60} horas`; if (minutes === 1_440) return 'Último 1 dia'; if (minutes === 2_880) return 'Últimos 2 dias'; return 'Últimos 7 dias' }
