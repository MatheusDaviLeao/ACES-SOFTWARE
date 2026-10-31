import { useQuery } from '@tanstack/react-query'
import type { MeasurementSessionStatus } from '@aces/shared'
import { Link, useParams } from 'react-router'
import { useState } from 'react'
import { getTechnicalDevices, getTechnicalEstablishments, getTechnicalSessionHistory } from '../services/api'
import { useAuth } from '../auth/useAuth'
import { formatDateTime } from '../utils/formatting'

export function TechnicalEstablishmentPage() {
  const id = Number(useParams().establishmentId)
  const { token, user, logout } = useAuth()
  const [deviceId, setDeviceId] = useState<number | undefined>()
  const [status, setStatus] = useState<MeasurementSessionStatus | undefined>()
  const [fromDate, setFromDate] = useState('')
  const [toDate, setToDate] = useState('')
  const [page, setPage] = useState(0)
  const validId = Number.isSafeInteger(id) && id > 0
  const places = useQuery({ queryKey: ['technical-establishments'], queryFn: () => getTechnicalEstablishments(token!), enabled: Boolean(token) })
  const devices = useQuery({ queryKey: ['technical-devices', id], queryFn: () => getTechnicalDevices(token!, id), enabled: Boolean(token) && validId })
  const sessions = useQuery({
    queryKey: ['technical-sessions', id, deviceId, status, fromDate, toDate, page],
    queryFn: () => getTechnicalSessionHistory(token!, id, { deviceId, status, from: toStartOfDay(fromDate), to: toEndOfDay(toDate), page }),
    enabled: Boolean(token) && validId,
  })
  const place = places.data?.find((candidate) => candidate.id === id)

  if (!validId) return <main className="page"><p>Local técnico inválido.</p><Link to="/dashboard">Voltar ao painel</Link></main>
  return <main className="page technical-page">
    <nav className="top-nav"><Link to="/dashboard">← Locais monitorados</Link><span>{user?.displayName} · <button className="text-button" onClick={logout}>Sair</button></span></nav>
    <p className="eyebrow">Painel técnico</p><h1>{place?.name ?? 'Local monitorado'}</h1>
    {place?.address && <p className="intro">{place.address}</p>}
    <Link className="link-button secondary-link" to={`/dashboard/locais/${id}/percepcoes`}>Consultar respostas perceptivas</Link>
    <section className="technical-section"><h2>Dispositivos</h2>{devices.isPending && <p>Carregando dispositivos…</p>}{devices.isError && <p className="error">{devices.error.message}</p>}<div className="device-list">{devices.data?.map((device) => <article key={device.id} className="device-card"><div><strong>{device.displayName}</strong><p>{device.hardwareVersion}</p></div><div><span className={`device-status ${device.status.toLowerCase()}`}>{deviceStatusLabel(device.status)}</span><small>Última medição: {formatDateTime(device.lastMeasurementAt)}</small></div></article>)}</div></section>
    <section className="technical-section"><div className="section-heading"><div><p className="section-label">Histórico</p><h2>Sessões</h2></div><p>Selecione uma sessão para abrir seus indicadores acústicos.</p></div>
      <form className="session-filters" onSubmit={(event) => { event.preventDefault(); setPage(0) }}>
        <label>Dispositivo<select value={deviceId ?? ''} onChange={(event) => { setDeviceId(event.target.value ? Number(event.target.value) : undefined); setPage(0) }}><option value="">Todos</option>{devices.data?.map((device) => <option key={device.id} value={device.id}>{device.displayName}</option>)}</select></label>
        <label>Estado<select value={status ?? ''} onChange={(event) => { setStatus((event.target.value || undefined) as MeasurementSessionStatus | undefined); setPage(0) }}><option value="">Todos</option><option value="ACTIVE">Ativa</option><option value="COMPLETED">Concluída</option><option value="FAILED">Falhou</option></select></label>
        <label>De<input type="date" value={fromDate} onChange={(event) => { setFromDate(event.target.value); setPage(0) }} /></label>
        <label>Até<input type="date" value={toDate} onChange={(event) => { setToDate(event.target.value); setPage(0) }} /></label>
      </form>
      {sessions.isPending && <p>Carregando sessões…</p>}{sessions.isError && <p className="error">{sessions.error.message}</p>}
      {sessions.data?.content.length === 0 && <p>Nenhuma sessão corresponde aos filtros selecionados.</p>}
      <div className="session-list">{sessions.data?.content.map((session) => <Link className="session-row" to={`/dashboard/sessoes/${session.id}?establishmentId=${id}`} key={session.id}><div><strong>Sessão #{session.id}</strong><p>{session.deviceDisplayName} · iniciada em {formatDateTime(session.startedAt)}</p></div><div><span className={`session-status ${session.status.toLowerCase()}`}>{sessionStatusLabel(session.status)}</span><small>{session.windowCount} janelas · {session.synthetic ? 'sintética' : session.synthetic === false ? 'não sintética' : 'sem janelas'}</small></div></Link>)}</div>
      {sessions.data && sessions.data.totalPages > 1 && <nav className="pagination"><button type="button" className="secondary-button" disabled={page === 0} onClick={() => setPage(page - 1)}>Anterior</button><span>Página {sessions.data.page + 1} de {sessions.data.totalPages}</span><button type="button" className="secondary-button" disabled={page + 1 >= sessions.data.totalPages} onClick={() => setPage(page + 1)}>Próxima</button></nav>}
    </section>
  </main>
}

function toStartOfDay(value: string) { return value ? `${value}T00:00:00Z` : undefined }
function toEndOfDay(value: string) { return value ? `${value}T23:59:59.999Z` : undefined }
function deviceStatusLabel(status: string) { return ({ ACTIVE: 'Ativo', INACTIVE: 'Inativo', ERROR: 'Erro' })[status] ?? status }
function sessionStatusLabel(status: string) { return ({ ACTIVE: 'Ativa', COMPLETED: 'Concluída', FAILED: 'Falhou' })[status] ?? status }
