import { useMutation, useQuery } from '@tanstack/react-query'
import { Link, useParams, useSearchParams } from 'react-router'
import { useState, type Dispatch, type SetStateAction } from 'react'
import { Bar, BarChart, CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import type { DemoSessionRequest, MeasurementWindow, SessionAnalysis, SoundEvent } from '@aces/shared'
import { createDemoSession, getSessionMeasurements, getSessionSoundEvents, getSoundClassifierStatus } from '../services/api'
import { useAuth } from '../auth/useAuth'
import { MonitoringTabs } from '../components/MonitoringTabs'

export function DashboardPage({ readOnlySessionId, backTo = '/', initialWindowMinutes, monitoringEstablishmentId, embedded = false }: { readOnlySessionId?: number, backTo?: string, initialWindowMinutes?: number, monitoringEstablishmentId?: number, embedded?: boolean }) {
  const { token, user, logout } = useAuth()
  const [generatedSessionId, setGeneratedSessionId] = useState<number | null>(null)
  const [windowMinutes, setWindowMinutes] = useState<number | undefined>(readOnlySessionId === undefined ? undefined : initialWindowMinutes ?? 15)
  const [autoRefreshEnabled, setAutoRefreshEnabled] = useState(true)
  const [demoConfig, setDemoConfig] = useState<DemoSessionRequest>({
    baseFrequencyHz: 1_000,
    amplitude: 0.5,
    durationMs: 15_000,
    windowDurationMs: 100,
  })
  const createSession = useMutation({
    mutationFn: (request: DemoSessionRequest) => createDemoSession(token!, request),
    onSuccess: (session) => setGeneratedSessionId(session.sessionId),
  })
  const sessionId = readOnlySessionId ?? generatedSessionId
  const readOnly = readOnlySessionId !== undefined
  const measurements = useQuery({
    queryKey: ['session-measurements', sessionId, windowMinutes],
    queryFn: () => getSessionMeasurements(token!, sessionId!, windowMinutes),
    enabled: sessionId !== null && token !== null,
    refetchInterval: (query) => autoRefreshEnabled && query.state.data?.status === 'ACTIVE' ? 5_000 : false,
    refetchIntervalInBackground: false,
  })
  const soundEvents = useQuery({
    queryKey: ['session-sound-events', sessionId, measurements.data?.status],
    queryFn: () => getSessionSoundEvents(token!, sessionId!),
    enabled: Boolean(readOnly && sessionId && token && user?.role === 'ADMIN'),
    refetchInterval: measurements.data?.status === 'ACTIVE' ? 5_000 : false,
    refetchIntervalInBackground: false,
  })

  const windows = measurements.data?.measurements ?? []
  const latest = windows.at(-1)
  const summary = summarizeWindows(windows)
  const analysis = measurements.data?.analysis
  const demoConfigIssue = getDemoConfigIssue(demoConfig)
  const dominantBand = latest?.bands.reduce((highest, band) => band.power > highest.power ? band : highest)
  const totalBandPower = latest?.bands.reduce((total, band) => total + band.power, 0)
  const timeSeries = windows.map((measurement) => ({
    capturedAt: new Intl.DateTimeFormat('pt-BR', { hour: '2-digit', minute: '2-digit', second: '2-digit' })
      .format(new Date(measurement.capturedAt)),
    rmsDbfs: measurement.rmsDbfs,
    peakDbfs: measurement.peakDbfs,
  }))
  const lastUpdatedAt = measurements.dataUpdatedAt > 0
    ? new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'medium' }).format(new Date(measurements.dataUpdatedAt))
    : null

  return (
    <section className={embedded ? 'dashboard embedded-dashboard' : 'page dashboard'}>
      {!embedded && <Link to={backTo}>← {readOnly ? 'Histórico de sessões' : 'Início'}</Link>}
      {!embedded && <p className="technical-session">Painel técnico · {user?.displayName} ({user?.role}) <button className="secondary-button" type="button" onClick={logout}>Sair</button></p>}
      <p className="eyebrow">Camada 1 · caracterização objetiva</p>
      <h1>{embedded ? 'Dashboards da simulação' : readOnly ? `Sessão acústica #${sessionId}` : 'Painel acústico'}</h1>
      <p className="intro">Indicadores mensuráveis da sessão, sem classificar o ambiente como bom, ruim ou adequado.</p>
      {monitoringEstablishmentId && <MonitoringTabs establishmentId={monitoringEstablishmentId} active="live" />}
      {readOnly && <label className="history-window">Período exibido
        <select value={windowMinutes ?? 'all'} onChange={(event) => setWindowMinutes(event.target.value === 'all' ? undefined : Number(event.target.value))}>
          <option value={2}>Últimos 2 minutos</option><option value={5}>Últimos 5 minutos</option><option value={10}>Últimos 10 minutos</option>{!monitoringEstablishmentId && <><option value={30}>Últimos 30 minutos</option><option value={60}>Última hora</option><option value="all">Sessão completa</option></>}
        </select>
      </label>}

      {!readOnly && <><details className="demo-settings">
        <summary>Configurar sinal sintético</summary>
        <p>Disponível apenas no perfil de desenvolvimento. A simulação gera PCM e usa a mesma pipeline de processamento das janelas recebidas.</p>
        <div className="demo-form">
          <NumberField label="Frequência base (Hz)" value={demoConfig.baseFrequencyHz} onChange={(value) => updateDemoConfig(setDemoConfig, 'baseFrequencyHz', value)} min={20} max={20_000} />
          <NumberField label="Amplitude" value={demoConfig.amplitude} onChange={(value) => updateDemoConfig(setDemoConfig, 'amplitude', value)} min={0.01} max={0.95} step={0.01} />
          <NumberField label="Duração (ms)" value={demoConfig.durationMs} onChange={(value) => updateDemoConfig(setDemoConfig, 'durationMs', value)} min={100} max={60_000} step={100} />
          <NumberField label="Janela (ms)" value={demoConfig.windowDurationMs} onChange={(value) => updateDemoConfig(setDemoConfig, 'windowDurationMs', value)} min={50} max={1_000} step={50} />
          <NumberField label="Variação de frequência (Hz)" value={demoConfig.frequencyVariationHz} onChange={(value) => updateDemoConfig(setDemoConfig, 'frequencyVariationHz', value)} min={0} max={5_000} />
          <NumberField label="Variação de amplitude" value={demoConfig.amplitudeVariation} onChange={(value) => updateDemoConfig(setDemoConfig, 'amplitudeVariation', value)} min={0} max={0.8} step={0.01} />
          <NumberField label="Tom adicional (Hz)" value={demoConfig.tonalFrequencyHz} onChange={(value) => updateDemoConfig(setDemoConfig, 'tonalFrequencyHz', value)} min={20} max={20_000} />
          <NumberField label="Amplitude do tom adicional" value={demoConfig.tonalAmplitude} onChange={(value) => updateDemoConfig(setDemoConfig, 'tonalAmplitude', value)} min={0} max={0.5} step={0.01} />
        </div>
        {demoConfigIssue && <p className="error">{demoConfigIssue}</p>}
      </details>
      <button type="button" onClick={() => createSession.mutate(demoConfig)} disabled={createSession.isPending || Boolean(demoConfigIssue)}>
        {createSession.isPending ? 'Gerando…' : 'Gerar sessão sintética'}
      </button>
      {createSession.isError && <p className="error">{createSession.error.message}</p>}</>}
      {measurements.isPending && <p>Carregando métricas…</p>}
      {measurements.isError && <p className="error">Não foi possível carregar os dados da sessão.</p>}
      {measurements.data && <div className="live-session-status">
        <span className={`session-status ${measurements.data.status.toLowerCase()}`} aria-live="polite">{measurements.data.status === 'ACTIVE' ? 'Sessão ativa' : measurements.data.status === 'COMPLETED' ? 'Sessão concluída' : 'Sessão com falha'}</span>
        <span>{measurements.data.status === 'ACTIVE' ? autoRefreshEnabled ? 'Atualização automática a cada 5 segundos.' : 'Atualização automática pausada.' : 'Atualização automática encerrada.'}</span>
        {lastUpdatedAt && <span>Última atualização: {lastUpdatedAt}.</span>}
        {measurements.data.status === 'ACTIVE' && <button type="button" className="secondary-button" aria-pressed={!autoRefreshEnabled} onClick={() => setAutoRefreshEnabled((enabled) => !enabled)}>{autoRefreshEnabled ? 'Pausar atualizações' : 'Retomar atualizações'}</button>}
        <button type="button" className="secondary-button" onClick={() => measurements.refetch()} disabled={measurements.isFetching}>{measurements.isFetching ? 'Atualizando…' : 'Atualizar agora'}</button>
      </div>}
      {measurements.data && !latest && <section className="empty-state"><h2>Sessão sem janelas</h2><p>Esta sessão ainda não recebeu dados PCM processáveis. Atualize a página quando novas janelas forem recebidas.</p></section>}

      {measurements.data && latest && (
        <>
          <section className="session-context" aria-labelledby="session-title">
            <div>
              <p className="section-label">Sessão #{measurements.data.sessionId}</p>
              <h2 id="session-title">Contexto da medição</h2>
              <p>{windows.length} {windows.length === 1 ? 'janela analisada' : 'janelas analisadas'} · {formatDuration(summary.totalDurationMs)} observados · {windowMinutes ? `últimos ${windowMinutes} min` : 'sessão completa'} · {measurements.data.sampleRateHz} Hz · estado {measurements.data.status}</p>
            </div>
            <ul className="badge-list" aria-label="Qualidade dos dados">
              <li>{latest.synthetic ? 'Dados sintéticos' : 'Dados de aquisição'}</li>
              <li>{latest.calibrated ? 'Calibrados' : 'Não calibrados'}</li>
              <li>Qualidade: {latest.quality}</li>
            </ul>
          </section>

          <section className="characterization" aria-labelledby="characterization-title">
            <p className="section-label">Caracterização do ambiente</p>
            <h2 id="characterization-title">O que foi observado nesta sessão</h2>
            <p>{buildCharacterization(analysis, latest)}</p>
          </section>

          <section className="metric-grid" aria-label="Indicadores objetivos disponíveis">
            <MetricCard label="Intensidade RMS" value={formatDbfs(latest.rmsDbfs)} detail={`Amplitude normalizada: ${latest.rms.toFixed(4)}`} />
            <MetricCard label="Pico de intensidade" value={formatDbfs(latest.peakDbfs)} detail={`Amplitude normalizada: ${latest.peak.toFixed(4)}`} />
            <MetricCard label="Variação de intensidade" value={analysis?.intensityVariationDb === null ? 'Dados insuficientes' : `${analysis?.intensityVariationDb?.toFixed(2) ?? 'Sem dado'} dB`} detail="P90 − P10 de RMS entre janelas" />
            <MetricCard label="Faixa com maior energia" value={dominantBand ? `${dominantBand.lowerHz}–${dominantBand.upperHz} Hz` : 'Sem dado'} detail="Maior potência digital na última janela" />
          </section>

          <section className="chart-card" aria-labelledby="intensity-chart-title">
            <div className="section-heading">
              <div>
                <p className="section-label">Intensidade no tempo</p>
                <h2 id="intensity-chart-title">RMS e pico por janela</h2>
              </div>
              <p>{windowMinutes ? `Acompanhamento dos últimos ${windowMinutes} minutos, atualizado enquanto a sessão estiver ativa.` : 'Dados de toda a sessão selecionada.'}</p>
            </div>
            <ResponsiveContainer width="100%" height={300}>
              <LineChart data={timeSeries} margin={{ top: 8, right: 20, left: 6, bottom: 4 }}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey="capturedAt" />
                <YAxis unit=" dBFS" domain={['auto', 'auto']} />
                <Tooltip formatter={formatDbfsTooltip} />
                <Line type="monotone" dataKey="rmsDbfs" name="RMS" stroke="var(--chart-rms)" strokeWidth={1.5} dot={false} connectNulls isAnimationActive={false} />
                <Line type="monotone" dataKey="peakDbfs" name="Pico" stroke="var(--chart-peak)" strokeWidth={1.5} dot={false} connectNulls isAnimationActive={false} />
              </LineChart>
            </ResponsiveContainer>
          </section>

          <section className="chart-card" aria-labelledby="spectrum-chart-title">
            <div className="section-heading">
              <div>
                <p className="section-label">Distribuição espectral</p>
                <h2 id="spectrum-chart-title">Potência digital por banda</h2>
              </div>
              <p>Potência da última janela: {formatPower(totalBandPower)} amplitude². Com amplitude fixa, a frequência desloca a potência entre as bandas; ela não muda a potência total de uma senoide.</p>
            </div>
            <ResponsiveContainer width="100%" height={300}>
              <BarChart data={latest.bands} margin={{ top: 8, right: 20, left: 6, bottom: 4 }}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey="name" />
                <YAxis />
                <Tooltip formatter={formatPowerTooltip} />
                <Bar dataKey="power" name="Potência" fill="var(--chart-spectrum)" radius={[5, 5, 0, 0]} isAnimationActive={false} />
              </BarChart>
            </ResponsiveContainer>
          </section>

          {user?.role === 'ADMIN' && <YamnetEventPanel events={soundEvents.data ?? []} loading={soundEvents.isPending} error={soundEvents.isError ? soundEvents.error.message : null} />}

          <section className="pending-indicators" aria-labelledby="analysis-title">
            <div>
              <p className="section-label">Indicadores experimentais da Camada 1</p>
              <h2 id="analysis-title">Eventos, tonalidade e atividade</h2>
              <p>As regras são calculadas no backend a partir das janelas PCM e devem ser interpretadas com seus parâmetros e período de análise.</p>
            </div>
            <div className="pending-grid">
              <AnalysisIndicator title="Sons tonais persistentes" value={formatTone(analysis)} detail="Três ou mais janelas consecutivas com picos espectrais próximos." />
              <AnalysisIndicator title="Tom persistente mais energético" value={formatDominantTone(analysis)} detail="Maior energia acumulada entre componentes tonais persistentes." />
              <AnalysisIndicator title="Período de maior atividade" value={formatActivityPeriod(analysis)} detail="Janelas agrupadas por minuto; ordenação pela intensidade RMS média." />
            </div>
          </section>
          <p className="disclaimer">dBFS é uma medida digital relativa. {latest.synthetic ? 'Estes dados são sintéticos. ' : ''}Dados não calibrados não representam dB SPL, conforto ou certificação de acessibilidade.</p>
        </>
      )}
    </section>
  )
}

export function YamnetEventPanel({ events, loading, error }: { events: SoundEvent[], loading: boolean, error: string | null }) {
  const { token } = useAuth()
  const status = useQuery({ queryKey: ['sound-classifier-status'], queryFn: () => getSoundClassifierStatus(token!), enabled: Boolean(token), refetchInterval: 30_000 })
  const yamnet = events.filter((event) => !event.modelVersion?.toLowerCase().startsWith('efficientat'))
  const efficientAt = events.filter((event) => event.modelVersion?.toLowerCase().startsWith('efficientat'))
  return <section className="chart-card" aria-labelledby="sound-events-title">
    <div className="section-heading"><div><p className="section-label">Classificação automática</p><h2 id="sound-events-title">Eventos identificados</h2></div><p>Resultados independentes dos modelos, atualizados durante a captura.</p></div>
    {loading && <p>Verificando eventos…</p>}{error && <p className="error">{error}</p>}
    {!loading && !error && <div className="sound-model-columns">
      <ModelEvents name="YAMNet" events={yamnet} available={status.data?.yamnet} />
      <ModelEvents name="EfficientAT MN04" events={efficientAt} available={status.data?.efficientAt} />
    </div>}
  </section>
}

function ModelEvents({ name, events, available }: { name: string, events: SoundEvent[], available: boolean | undefined }) {
  const latestEvent = events.reduce<SoundEvent | null>((latest, event) => !latest || new Date(event.endedAt).getTime() > new Date(latest.endedAt).getTime() ? event : latest, null)
  const previousEvents = latestEvent ? events.filter((event) => event.id !== latestEvent.id) : []
  return <section className="sound-model-column" aria-label={name}>
    <h3>{name}</h3>
    {available === false && <p className="error">Modelo indisponível para novas classificações.</p>}
    {events.length === 0 && available !== false && <p className="form-note">Nenhum evento classificado nesta sessão até o momento.</p>}
    {latestEvent && <article className={`latest-sound-event${latestEvent.source === 'LIVE_UDP_ACTIVE' ? ' ongoing' : ''}`} aria-label="Último evento identificado">
      <p className="section-label">Último evento registrado</p><h3>{latestEvent.displayGroup}</h3><strong>{latestEvent.description}</strong><small>{eventTiming(latestEvent)}</small>
    </article>}
    {previousEvents.length > 0 && <><h3 className="sound-event-history-title">Eventos anteriores</h3><div className="sound-event-list">{previousEvents.map((event) => <article key={event.id} className={`sound-event-card${event.source === 'LIVE_UDP_ACTIVE' ? ' ongoing' : ''}`}><p className="section-label">{event.displayGroup}</p><strong>{event.description}</strong><small>{eventTiming(event)}</small></article>)}</div></>}
  </section>
}

function formatEventTime(timestamp: string) {
  return new Intl.DateTimeFormat('pt-BR', { hour: '2-digit', minute: '2-digit', second: '2-digit' }).format(new Date(timestamp))
}

function eventTiming(event: SoundEvent) {
  return event.source === 'LIVE_UDP_ACTIVE'
    ? `Iniciado às ${formatEventTime(event.startedAt)} · em andamento há ${event.durationSeconds.toFixed(1)} s`
    : `Ocorrido das ${formatEventTime(event.startedAt)} às ${formatEventTime(event.endedAt)} · duração aproximada: ${event.durationSeconds.toFixed(1)} s`
}

export function SessionDashboardPage() {
  const sessionId = Number(useParams().sessionId)
  const [searchParams] = useSearchParams()
  const establishmentId = Number(searchParams.get('establishmentId'))
  if (!Number.isSafeInteger(sessionId) || sessionId <= 0) {
    return <main className="page"><p>Sessão inválida.</p><Link to="/dashboard">Voltar ao painel técnico</Link></main>
  }
  const backTo = Number.isSafeInteger(establishmentId) && establishmentId > 0
    ? `/dashboard/locais/${establishmentId}`
    : '/dashboard'
  return <DashboardPage readOnlySessionId={sessionId} backTo={backTo} monitoringEstablishmentId={Number.isSafeInteger(establishmentId) && establishmentId > 0 ? establishmentId : undefined} />
}

function MetricCard({ label, value, detail }: { label: string, value: string, detail: string }) {
  return <article className="metric-card"><p>{label}</p><strong>{value}</strong><span>{detail}</span></article>
}

function AnalysisIndicator({ title, value, detail }: { title: string, value: string, detail: string }) {
  return <article className="pending-card"><h3>{title}</h3><p>{value}</p><span>{detail}</span></article>
}

function summarizeWindows(windows: MeasurementWindow[]) {
  return {
    totalDurationMs: windows.reduce((total, window) => total + window.durationMs, 0),
  }
}

function buildCharacterization(analysis: SessionAnalysis | undefined, latest: MeasurementWindow) {
  const intensity = `A última janela registrou RMS de ${formatDbfs(latest.rmsDbfs)} e pico de ${formatDbfs(latest.peakDbfs)}.`
  const variation = analysis?.intensityVariationDb === null || analysis?.intensityVariationDb === undefined
    ? ' Ainda não há janelas suficientes para caracterizar a variação temporal de intensidade.'
    : ` A variação de intensidade (P90 − P10) foi de ${analysis.intensityVariationDb.toFixed(2)} dB.`
  return `${intensity}${variation}`
}

function formatDbfs(value: number | null) {
  return value === null ? 'Silêncio digital' : `${value.toFixed(2)} dBFS`
}

function formatDbfsTooltip(value: unknown) {
  return typeof value === 'number' ? `${value.toFixed(2)} dBFS` : 'Sem dado'
}

function formatPowerTooltip(value: unknown) {
  return typeof value === 'number' ? `${formatPower(value)} amplitude²` : 'Sem dado'
}

function formatPower(value: number | undefined) {
  if (value === undefined || !Number.isFinite(value)) return 'Sem dado'
  if (Math.abs(value) < 0.000_001) return '≈ 0'
  return new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 6 }).format(value)
}

function formatTone(analysis: SessionAnalysis | undefined) {
  const tones = analysis?.persistentTonalComponents ?? []
  return tones.length > 0 ? tones.map((tone) => `≈ ${tone.frequencyHz.toFixed(0)} Hz`).join(', ') : 'Nenhum identificado'
}

function formatDominantTone(analysis: SessionAnalysis | undefined) {
  const tone = analysis?.dominantPersistentTonalComponent
  return tone ? `≈ ${tone.frequencyHz.toFixed(0)} Hz` : 'Nenhum identificado'
}

function formatActivityPeriod(analysis: SessionAnalysis | undefined) {
  const period = [...(analysis?.activityPeriods ?? [])].sort((first, second) =>
    (second.averageRmsDbfs ?? -Infinity) - (first.averageRmsDbfs ?? -Infinity)).at(0)
  return period ? new Intl.DateTimeFormat('pt-BR', { hour: '2-digit', minute: '2-digit' }).format(new Date(period.startedAt)) : 'Dados insuficientes'
}

function updateDemoConfig(
  setDemoConfig: Dispatch<SetStateAction<DemoSessionRequest>>,
  field: keyof DemoSessionRequest,
  value: number | undefined,
) {
  setDemoConfig((config) => ({ ...config, [field]: value }))
}

function getDemoConfigIssue(config: DemoSessionRequest) {
  const baseFrequencyHz = config.baseFrequencyHz ?? 1_000
  const frequencyVariationHz = config.frequencyVariationHz ?? 0
  const amplitude = config.amplitude ?? 0.5
  const amplitudeVariation = config.amplitudeVariation ?? 0
  const tonalAmplitude = config.tonalAmplitude ?? 0
  const tonalFrequencyHz = config.tonalFrequencyHz ?? 0
  const maximumAmplitude = amplitude * (1 + amplitudeVariation) + tonalAmplitude
  if (tonalAmplitude > 0 && tonalFrequencyHz <= 0) return 'Informe a frequência do tom adicional quando sua amplitude for maior que zero.'
  if (baseFrequencyHz - frequencyVariationHz <= 0 || baseFrequencyHz + frequencyVariationHz >= 24_000) {
    return 'A frequência base, incluindo a variação, deve permanecer entre 0 e 24.000 Hz.'
  }
  if (tonalFrequencyHz >= 24_000) return 'O tom adicional deve permanecer abaixo de 24.000 Hz.'
  if (maximumAmplitude > 0.95) return 'A amplitude máxima combinada deve ser de no máximo 0,95 para evitar recorte do PCM.'
  return null
}

function NumberField({ label, value, onChange, min, max, step = 1 }: {
  label: string, value: number | undefined, onChange: (value: number | undefined) => void, min: number, max: number, step?: number
}) {
  return <label>{label}<input type="number" value={value ?? ''} min={min} max={max} step={step}
    onChange={(event) => onChange(event.target.value === '' ? undefined : Number(event.target.value))} /></label>
}

function formatDuration(durationMs: number) {
  return durationMs >= 1_000 ? `${(durationMs / 1_000).toFixed(1)} s` : `${durationMs.toFixed(0)} ms`
}
