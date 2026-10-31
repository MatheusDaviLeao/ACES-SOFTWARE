import { useQuery } from '@tanstack/react-query'
import type { PerceptualDimensionSummary } from '@aces/shared'
import { Link, useParams } from 'react-router'
import { useState } from 'react'
import { getPerceptualAnalysis, getTechnicalEstablishments } from '../services/api'
import { useAuth } from '../auth/useAuth'

export function PerceptualAnalysisPage() {
  const id = Number(useParams().establishmentId)
  const { token, user, logout } = useAuth()
  const [fromDate, setFromDate] = useState('')
  const [toDate, setToDate] = useState('')
  const validId = Number.isSafeInteger(id) && id > 0
  const places = useQuery({ queryKey: ['technical-establishments'], queryFn: () => getTechnicalEstablishments(token!), enabled: Boolean(token) })
  const analysis = useQuery({
    queryKey: ['perceptual-analysis', id, fromDate, toDate],
    queryFn: () => getPerceptualAnalysis(token!, id, { from: toStartOfDay(fromDate), to: toEndOfDay(toDate) }),
    enabled: Boolean(token) && validId,
  })
  const name = places.data?.find((place) => place.id === id)?.name ?? 'Local monitorado'

  if (!validId) return <main className="page"><p>Local técnico inválido.</p><Link to="/dashboard">Voltar ao painel</Link></main>
  return <main className="page technical-page">
    <nav className="top-nav"><Link to={`/dashboard/locais/${id}`}>← Histórico técnico</Link><span>{user?.displayName} · <button className="text-button" onClick={logout}>Sair</button></span></nav>
    <p className="eyebrow">Pesquisa exploratória · Camada 2</p><h1>Percepções sobre {name}</h1>
    <p className="intro">A consulta usa somente respostas completas, publicadas e autorizadas para pesquisa. Ela descreve associações possíveis por período; não calcula conforto, diagnóstico ou causalidade a partir do áudio.</p>
    <section className="technical-section"><h2>Período de comparação</h2><form className="session-filters" onSubmit={(event) => event.preventDefault()}>
      <label>De<input type="date" value={fromDate} onChange={(event) => setFromDate(event.target.value)} /></label>
      <label>Até<input type="date" value={toDate} onChange={(event) => setToDate(event.target.value)} /></label>
    </form></section>
    {analysis.isPending && <p>Carregando respostas consentidas…</p>}{analysis.isError && <p className="error">{analysis.error.message}</p>}
    {analysis.data && <><section className="technical-section"><p className="section-label">Contexto disponível</p><h2>Sessões acústicas no período</h2><p><strong>{analysis.data.objectiveSessionCount}</strong> {analysis.data.objectiveSessionCount === 1 ? 'sessão registrada' : 'sessões registradas'} no mesmo intervalo. Esse número não cria vínculo individual entre uma sessão e uma resposta.</p></section>
      <section className="perceptual-analysis"><p className="section-label">Respostas consentidas</p><h2>Questionário perceptivo</h2>
        {!analysis.data.consentedResponses.available && <p>Há dados insuficientes para apresentar médias. O limiar é de cinco respostas consentidas, completas e publicadas.</p>}
        {analysis.data.consentedResponses.available && <><p>Resumo de {analysis.data.consentedResponses.responseCount} respostas. Compare este conjunto com o contexto acústico e operacional do local; não interprete como relação causal.</p><div className="perceptual-summary-grid">
          <AnalysisCard label="Conforto com a intensidade" summary={analysis.data.consentedResponses.intensityComfort!} />
          <AnalysisCard label="Previsibilidade dos sons" summary={analysis.data.consentedResponses.soundPredictability!} />
          <AnalysisCard label="Conforto com sons repetitivos" summary={analysis.data.consentedResponses.repetitiveSoundComfort!} />
          <AnalysisCard label="Facilidade para conversar" summary={analysis.data.consentedResponses.conversationEase!} />
        </div></>}
      </section></>}
  </main>
}

function AnalysisCard({ label, summary }: { label: string, summary: PerceptualDimensionSummary }) {
  return <article><span>{label}</span><strong>{ratingLabel(summary.averageRating)}</strong><small>Média: {summary.averageRating.toFixed(1)} de 5</small></article>
}

function ratingLabel(value: number) { return ['Péssimo', 'Ruim', 'Normal', 'Bom', 'Excelente'][Math.max(0, Math.min(4, Math.round(value) - 1))] }
function toStartOfDay(value: string) { return value ? `${value}T00:00:00Z` : undefined }
function toEndOfDay(value: string) { return value ? `${value}T23:59:59.999Z` : undefined }
