import { useQuery } from '@tanstack/react-query'
import { useMemo, useState } from 'react'
import { Bar, BarChart, CartesianGrid, ComposedChart, Line, ResponsiveContainer, Scatter, Tooltip, XAxis, YAxis } from 'recharts'
import type { AcousticOverview } from '@aces/shared'
import { getAcousticOverview, getSimulatedVideoOverview } from '../services/api'

const PERIODS = [{ label: 'Hoje', hours: 24 }, { label: '7 dias', hours: 24 * 7 }, { label: '30 dias', hours: 24 * 30 }]

export function AcousticOverviewPanel({ token, establishmentId, simulated = false, from: fixedFrom, to: fixedTo }: { token: string, establishmentId?: number, simulated?: boolean, from?: string, to?: string }) {
  const [hours, setHours] = useState(24)
  const to = fixedTo ?? new Date().toISOString()
  const from = fixedFrom ?? new Date(Date.now() - hours * 3_600_000).toISOString()
  const overview = useQuery({ queryKey: [simulated ? 'simulated-video-overview' : 'acoustic-overview', establishmentId, hours], queryFn: () => simulated ? getSimulatedVideoOverview(token, from, to) : getAcousticOverview(token, establishmentId!, from, to) })
  if (overview.isPending) return <section className="technical-section"><p>Carregando visão geral acústica…</p></section>
  if (overview.isError) return <section className="technical-section"><p className="error">{overview.error.message}</p></section>
  if (!overview.data) return null
  return <section className="technical-overview" aria-labelledby="overview-title">
    <div className="section-heading"><div><p className="section-label">{simulated ? 'Visão da simulação' : 'Visão do ambiente'}</p><h2 id="overview-title">{simulated ? 'Atividade acústica do vídeo' : 'Atividade acústica do local'}</h2></div><p>Os sons identificados são hipóteses do modelo, não uma avaliação de conforto.</p></div>
    {!fixedFrom && !fixedTo && <div className="overview-periods" aria-label="Período da visão geral">{PERIODS.map((period) => <button type="button" className={hours === period.hours ? 'active' : 'secondary-button'} onClick={() => setHours(period.hours)} key={period.hours}>{period.label}</button>)}</div>}
    <Summary overview={overview.data} />
    {!overview.data.classifierAvailable && <p className="form-note">Classificação de sons indisponível. As métricas DSP e os gráficos técnicos continuam disponíveis.</p>}
    <section className="chart-card"><div className="section-heading"><div><p className="section-label">Fontes possíveis</p><h3>Sons identificados</h3></div><p>Tempo estimado por categoria, reunindo as detecções dos dois modelos. Categorias podem ocorrer ao mesmo tempo.</p></div><SoundBars categories={overview.data.soundCategories} /></section>
    <section className="chart-card"><div className="section-heading"><div><p className="section-label">Nível e ocorrências</p><h3>Linha do tempo</h3></div><p>RMS digital e marcações de possíveis eventos classificados.</p></div><Timeline overview={overview.data} /></section>
  </section>
}

function Summary({ overview }: { overview: AcousticOverview }) {
  const top = overview.soundCategories[0]
  return <section className="metric-grid overview-summary"><Card label="Tempo analisado" value={formatDuration(overview.coveredSeconds)} detail={overview.coverageRatio === null ? 'Sem cobertura' : `${Math.round(overview.coverageRatio * 100)}% do período`} /><Card label="Fonte mais presente" value={top?.name ?? 'Sem classificação'} detail={top ? `${formatDuration(top.detectedSeconds)} estimados` : 'Modelo sem eventos no período'} /><Card label="Última medição" value={overview.lastMeasurementAt ? new Intl.DateTimeFormat('pt-BR', { hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit' }).format(new Date(overview.lastMeasurementAt)) : 'Sem dados'} detail="Dados digitais não calibrados" /></section>
}
function Card({ label, value, detail }: { label: string, value: string, detail: string }) { return <article className="metric-card"><p>{label}</p><strong>{value}</strong><span>{detail}</span></article> }
function SoundBars({ categories }: { categories: AcousticOverview['soundCategories'] }) {
  if (categories.length === 0) return <div className="empty-state"><p>Nenhuma fonte sonora classificada no período.</p></div>
  const data = categories.map((category) => ({ ...category, minutes: Number((category.detectedSeconds / 60).toFixed(1)) }))
  return <ResponsiveContainer width="100%" height={Math.max(230, data.length * 48)}><BarChart data={data} layout="vertical" margin={{ left: 14, right: 24 }}><CartesianGrid strokeDasharray="3 3" /><XAxis type="number" unit=" min" /><YAxis type="category" dataKey="name" width={145} /><Tooltip formatter={(value, _, item) => [`${Number(value).toFixed(1)} min · ${item.payload.episodes} episódio(s)`, 'Presença estimada']} /><Bar dataKey="minutes" name="Presença estimada" fill="var(--chart-spectrum)" radius={[0, 5, 5, 0]} isAnimationActive={false} /></BarChart></ResponsiveContainer>
}
function Timeline({ overview }: { overview: AcousticOverview }) {
  const data = useMemo(() => overview.timeline.map((point) => ({ ...point, time: new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(point.startedAt)) })), [overview.timeline])
  const markers = overview.eventMarkers.map((event) => { const closest = overview.timeline.reduce((best, point) => Math.abs(new Date(point.startedAt).getTime() - new Date(event.startedAt).getTime()) < Math.abs(new Date(best.startedAt).getTime() - new Date(event.startedAt).getTime()) ? point : best, overview.timeline[0]); return { time: closest ? new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(closest.startedAt)) : '', rmsDbfs: closest?.rmsDbfs, name: event.name } })
  if (data.length === 0) return <div className="empty-state"><p>Sem medições no período selecionado.</p></div>
  return <ResponsiveContainer width="100%" height={300}><ComposedChart data={data} margin={{ top: 8, right: 20, left: 6, bottom: 4 }}><CartesianGrid strokeDasharray="3 3" /><XAxis dataKey="time" minTickGap={50} /><YAxis unit=" dBFS" domain={['auto', 'auto']} /><Tooltip formatter={(value) => typeof value === 'number' ? `${value.toFixed(2)} dBFS` : 'Sem dado'} /><Line type="monotone" dataKey="rmsDbfs" name="RMS médio" stroke="var(--chart-rms)" strokeWidth={1.5} dot={false} connectNulls isAnimationActive={false} /><Line type="monotone" dataKey="peakDbfs" name="Pico" stroke="var(--chart-peak)" strokeWidth={1.5} dot={false} connectNulls isAnimationActive={false} /><Scatter data={markers} dataKey="rmsDbfs" name="Possível evento classificado" fill="var(--chart-variation)" isAnimationActive={false} /></ComposedChart></ResponsiveContainer>
}
function formatDuration(seconds: number) { if (seconds < 60) return `${Math.round(seconds)} s`; return `${(seconds / 60).toFixed(seconds < 600 ? 1 : 0)} min` }
