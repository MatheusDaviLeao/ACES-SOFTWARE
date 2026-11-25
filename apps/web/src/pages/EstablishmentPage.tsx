import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { ContributionSummary, PerceptualAssessment, PerceptualRating, PerceptualSummary } from '@aces/shared'
import { Link, useParams } from 'react-router'
import { useState } from 'react'
import { getContributionSummary, getEstablishment, getOwnReview, saveReview } from '../services/api'
import { useAuth } from '../auth/useAuth'
import { EstablishmentImageGallery } from '../components/EstablishmentImageGallery'
import { ContributionProfile, contributionLevelFor } from '../components/ContributionProfile'

type PerceptionForm = {
  intensityComfortRating: PerceptualRating | 0
  soundPredictabilityRating: PerceptualRating | 0
  repetitiveSoundComfortRating: PerceptualRating | 0
  conversationEaseRating: PerceptualRating | 0
  visitDate: string
}

const emptyPerception: PerceptionForm = {
  intensityComfortRating: 0, soundPredictabilityRating: 0, repetitiveSoundComfortRating: 0,
  conversationEaseRating: 0, visitDate: '',
}
const today = new Date().toISOString().slice(0, 10)

export function EstablishmentPage() {
  const { establishmentId } = useParams()
  const id = Number(establishmentId)
  const place = useQuery({ queryKey: ['establishment', id], queryFn: () => getEstablishment(id), enabled: Number.isSafeInteger(id) && id > 0 })
  const { token, user } = useAuth()
  const client = useQueryClient()
  const [ratingOverride, setRatingOverride] = useState<number | null>(null)
  const [commentOverride, setCommentOverride] = useState<string | null>(null)
  const [includePerceptionOverride, setIncludePerceptionOverride] = useState<boolean | null>(null)
  const [perceptionOverride, setPerceptionOverride] = useState<PerceptionForm | null>(null)
  const [contributionCelebration, setContributionCelebration] = useState<ContributionSummary | null>(null)
  const ownReview = useQuery({
    queryKey: ['own-review', id], queryFn: () => getOwnReview(token!, id), enabled: Boolean(token) && Number.isSafeInteger(id) && id > 0,
  })
  const rating = ratingOverride ?? ownReview.data?.rating ?? 0
  const comment = commentOverride ?? ownReview.data?.comment ?? ''
  const includePerception = includePerceptionOverride ?? Boolean(ownReview.data?.perception)
  const perception = perceptionOverride ?? toPerceptionForm(ownReview.data?.perception)
  const perceptionComplete = perception.intensityComfortRating > 0 && perception.soundPredictabilityRating > 0
    && perception.repetitiveSoundComfortRating > 0 && perception.conversationEaseRating > 0
  const save = useMutation({
    mutationFn: () => saveReview(token!, id, {
      rating, comment, removePerception: !includePerception && Boolean(ownReview.data?.perception),
      perception: includePerception ? {
        intensityComfortRating: perception.intensityComfortRating as PerceptualRating,
        soundPredictabilityRating: perception.soundPredictabilityRating as PerceptualRating,
        repetitiveSoundComfortRating: perception.repetitiveSoundComfortRating as PerceptualRating,
        conversationEaseRating: perception.conversationEaseRating as PerceptualRating,
        visitDate: perception.visitDate || undefined, researchConsent: false,
      } : undefined,
    }),
    onSuccess: async () => {
      client.invalidateQueries({ queryKey: ['establishment', id] })
      client.invalidateQueries({ queryKey: ['establishments'] })
      client.invalidateQueries({ queryKey: ['own-review', id] })
      client.invalidateQueries({ queryKey: ['contribution-summary'] })
      const summary = await getContributionSummary(token!)
      setContributionCelebration(summary)
    },
  })

  if (!Number.isSafeInteger(id) || id <= 0) return <main className="page"><p>Local inválido.</p><Link to="/">Voltar</Link></main>
  if (place.isPending) return <main className="page"><p>Carregando local…</p></main>
  if (place.isError || !place.data) return <main className="page"><p className="error">Não foi possível encontrar este local.</p><Link to="/">Voltar aos locais</Link></main>
  const data = place.data

  return <main className="page place-page">
    <nav className="top-nav"><Link to="/">← Locais</Link></nav>
    <p className="eyebrow">{data.category ?? 'Local'}</p><h1>{data.name}</h1>
    {data.description && <p className="intro">{data.description}</p>}{data.address && <p className="place-address">{data.address}</p>}
    <EstablishmentImageGallery establishmentId={data.id} establishmentName={data.name} images={data.images} />
    <section className="rating-overview" aria-label="Resumo das avaliações"><strong>{data.averageRating?.toFixed(1) ?? '—'}</strong><div><StarRating rating={Math.round(data.averageRating ?? 0)} /><p>{data.reviewCount === 1 ? '1 avaliação' : `${data.reviewCount} avaliações`}</p></div></section>
    <PerceptualPublicSummary summary={data.perceptualSummary} />

    <section className="review-section"><h2>{ownReview.data ? 'Atualize sua experiência' : 'Compartilhe sua experiência'}</h2>
      {!user && <p>Para avaliar este local, <Link to="/login">entre na sua conta</Link> ou <Link to="/cadastro">crie uma conta</Link>.</p>}
      {user && <form className="review-form" onSubmit={(event) => { event.preventDefault(); if (rating && (!includePerception || perceptionComplete)) save.mutate() }}>
        <fieldset><legend>Sua avaliação geral</legend><div className="star-input" aria-label="Escolha uma nota de 1 a 5 estrelas">{[1, 2, 3, 4, 5].map((value) => <button key={value} type="button" className={value <= rating ? 'selected' : ''} onClick={() => setRatingOverride(value)} aria-label={`${value} estrela${value > 1 ? 's' : ''}`}>★</button>)}</div></fieldset>
        <label>Comentário <span>(opcional)</span><textarea value={comment} maxLength={1000} onChange={(event) => setCommentOverride(event.target.value)} placeholder="Conte sua experiência" /></label>
        <label className="perception-toggle"><input type="checkbox" checked={includePerception} onChange={(event) => setIncludePerceptionOverride(event.target.checked)} /> Responder perguntas sobre o local <span>(opcional)</span></label>
        {includePerception && <fieldset className="perception-questionnaire" aria-label="Perguntas sobre o local">
          <PerceptionQuestion id="intensity" label="Você ficou confortável?" options={['Não', 'Sim']} value={perception.intensityComfortRating} onChange={(value) => setPerceptionOverride({ ...perception, intensityComfortRating: value })} />
          <PerceptionQuestion id="predictability" label="Houve sons repentinos?" options={['Não', 'Sim']} value={perception.soundPredictabilityRating} onChange={(value) => setPerceptionOverride({ ...perception, soundPredictabilityRating: value })} />
          <PerceptionQuestion id="repetitive" label="Teve sons irritantes? (música, motor)" options={['Não', 'Sim']} value={perception.repetitiveSoundComfortRating} onChange={(value) => setPerceptionOverride({ ...perception, repetitiveSoundComfortRating: value })} />
          <PerceptionQuestion id="conversation" label="Você conseguiu falar e ser ouvido?" options={['Não', 'Sim']} value={perception.conversationEaseRating} onChange={(value) => setPerceptionOverride({ ...perception, conversationEaseRating: value })} />
          <label>Data aproximada da visita <span>(opcional)</span><input type="date" max={today} value={perception.visitDate} onChange={(event) => setPerceptionOverride({ ...perception, visitDate: event.target.value })} /></label>
        </fieldset>}
        <button type="submit" disabled={!rating || save.isPending || (includePerception && !perceptionComplete)}>{save.isPending ? 'Salvando…' : 'Publicar avaliação'}</button>
        {save.isError && <p className="error">{save.error.message}</p>}{includePerception && !perceptionComplete && <p className="error">Responda às quatro perguntas ou desmarque o questionário.</p>}
      </form>}
    </section>

    <section className="reviews-list"><h2>Avaliações da comunidade</h2>{data.reviews.length === 0 && <p>Ainda não há avaliações publicadas para este local.</p>}
      {data.reviews.map((review) => <article className="review-card" key={review.id}><div><strong>{review.authorDisplayName}</strong><StarRating rating={review.rating} /></div>{review.comment && <p>{review.comment}</p>}<time dateTime={review.createdAt}>{new Intl.DateTimeFormat('pt-BR', { dateStyle: 'medium' }).format(new Date(review.createdAt))}</time></article>)}
    </section>
    {contributionCelebration && <ContributionCelebration summary={contributionCelebration} onClose={() => setContributionCelebration(null)} />}
  </main>
}

function ContributionCelebration({ summary, onClose }: { summary: ContributionSummary, onClose: () => void }) {
  const level = contributionLevelFor(summary.publishedReviewCount)
  return <div className="contribution-celebration-backdrop" role="presentation">
    <section className="contribution-celebration" role="dialog" aria-modal="true" aria-labelledby="contribution-celebration-title">
      <div className="celebration-stars" aria-hidden="true"><span>✦</span><span>★</span><span>✧</span></div>
      <p className="eyebrow">Avaliação publicada</p>
      <h2 id="contribution-celebration-title">Obrigado por compartilhar sua experiência.</h2>
      <p>Seu relato ajuda outras pessoas a conhecerem melhor este ambiente.</p>
      <ContributionProfile summary={summary} />
      <p className="celebration-level">Seu nível atual é <strong>{level.name}</strong>.</p>
      <button type="button" autoFocus onClick={onClose}>Continuar</button>
    </section>
  </div>
}

function PerceptionQuestion({ id, label, options, value, onChange }: { id: string, label: string, options: readonly string[], value: PerceptualRating | 0, onChange: (value: PerceptualRating) => void }) {
  return <fieldset className="perception-question"><legend>{label}</legend><div className="likert-options">{options.map((text, index) => {
    const rating = (index + 1) as PerceptualRating
    return <label key={text}><input type="radio" name={id} checked={value === rating} onChange={() => onChange(rating)} /> {text}</label>
  })}</div></fieldset>
}

function PerceptualPublicSummary({ summary }: { summary: PerceptualSummary }) {
  return <section className="perceptual-summary" aria-labelledby="perceptual-summary-title"><h2 id="perceptual-summary-title">Resumo da comunidade</h2>
    {!summary.available && <p>Ainda não há respostas suficientes para exibir um resumo. São necessárias ao menos cinco respostas completas; relatos individuais não são publicados.</p>}
    {summary.available && <div className="perceptual-summary-grid"><SummaryCard label="Conforto com a intensidade" value={summary.intensityComfort!.averageRating} /><SummaryCard label="Previsibilidade dos sons" value={summary.soundPredictability!.averageRating} /><SummaryCard label="Conforto com sons repetitivos" value={summary.repetitiveSoundComfort!.averageRating} /><SummaryCard label="Facilidade para conversar" value={summary.conversationEase!.averageRating} /></div>}
  </section>
}

function SummaryCard({ label, value }: { label: string, value: number }) { return <article><span>{label}</span><strong>{ratingLabel(value)}</strong><small>Média: {value.toFixed(1)} de 5</small></article> }
function ratingLabel(value: number) { return ['Péssimo', 'Ruim', 'Normal', 'Bom', 'Excelente'][Math.max(0, Math.min(4, Math.round(value) - 1))] }

function toPerceptionForm(perception: PerceptualAssessment | null | undefined): PerceptionForm {
  return perception ? {
    intensityComfortRating: perception.intensityComfortRating, soundPredictabilityRating: perception.soundPredictabilityRating,
    repetitiveSoundComfortRating: perception.repetitiveSoundComfortRating, conversationEaseRating: perception.conversationEaseRating,
    visitDate: perception.visitDate ?? '',
  } : emptyPerception
}

export function StarRating({ rating }: { rating: number }) { return <span className="stars" aria-label={`${rating} de 5 estrelas`}>{[1, 2, 3, 4, 5].map((value) => <span key={value} aria-hidden="true" className={value <= rating ? 'filled' : ''}>★</span>)}</span> }
