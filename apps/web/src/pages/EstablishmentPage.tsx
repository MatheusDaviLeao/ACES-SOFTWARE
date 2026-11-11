import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { PerceptualAssessment, PerceptualRating, PerceptualSummary } from '@aces/shared'
import { Link, useParams } from 'react-router'
import { useState } from 'react'
import { getEstablishment, getOwnReview, saveReview } from '../services/api'
import { useAuth } from '../auth/useAuth'
import { EstablishmentImageGallery } from '../components/EstablishmentImageGallery'

type PerceptionForm = {
  intensityComfortRating: PerceptualRating | 0
  soundPredictabilityRating: PerceptualRating | 0
  repetitiveSoundComfortRating: PerceptualRating | 0
  conversationEaseRating: PerceptualRating | 0
  visitDate: string
  researchConsent: boolean
}

const emptyPerception: PerceptionForm = {
  intensityComfortRating: 0, soundPredictabilityRating: 0, repetitiveSoundComfortRating: 0,
  conversationEaseRating: 0, visitDate: '', researchConsent: false,
}
const today = new Date().toISOString().slice(0, 10)

export function EstablishmentPage() {
  const { establishmentId } = useParams()
  const id = Number(establishmentId)
  const place = useQuery({ queryKey: ['establishment', id], queryFn: () => getEstablishment(id), enabled: Number.isSafeInteger(id) && id > 0 })
  const { token, user, logout } = useAuth()
  const client = useQueryClient()
  const [ratingOverride, setRatingOverride] = useState<number | null>(null)
  const [commentOverride, setCommentOverride] = useState<string | null>(null)
  const [includePerceptionOverride, setIncludePerceptionOverride] = useState<boolean | null>(null)
  const [perceptionOverride, setPerceptionOverride] = useState<PerceptionForm | null>(null)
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
        visitDate: perception.visitDate || undefined, researchConsent: perception.researchConsent,
      } : undefined,
    }),
    onSuccess: () => {
      client.invalidateQueries({ queryKey: ['establishment', id] })
      client.invalidateQueries({ queryKey: ['establishments'] })
      client.invalidateQueries({ queryKey: ['own-review', id] })
    },
  })

  if (!Number.isSafeInteger(id) || id <= 0) return <main className="page"><p>Local inválido.</p><Link to="/">Voltar</Link></main>
  if (place.isPending) return <main className="page"><p>Carregando local…</p></main>
  if (place.isError || !place.data) return <main className="page"><p className="error">Não foi possível encontrar este local.</p><Link to="/">Voltar aos locais</Link></main>
  const data = place.data

  return <main className="page place-page">
    <nav className="top-nav"><Link to="/">← Locais</Link>{user && <span>Olá, {user.displayName} · <button className="text-button" onClick={logout}>Sair</button></span>}</nav>
    <p className="eyebrow">{data.category ?? 'Local'}</p><h1>{data.name}</h1>
    {data.description && <p className="intro">{data.description}</p>}{data.address && <p className="place-address">{data.address}</p>}
    <EstablishmentImageGallery establishmentId={data.id} establishmentName={data.name} images={data.images} />
    <section className="rating-overview" aria-label="Resumo das avaliações"><strong>{data.averageRating?.toFixed(1) ?? '—'}</strong><div><StarRating rating={Math.round(data.averageRating ?? 0)} /><p>{data.reviewCount === 1 ? '1 avaliação' : `${data.reviewCount} avaliações`}</p></div></section>
    <PerceptualPublicSummary summary={data.perceptualSummary} />

    <section className="review-section"><h2>{ownReview.data ? 'Atualize sua experiência' : 'Compartilhe sua experiência'}</h2>
      {!user && <p>Para avaliar este local, <Link to="/login">entre na sua conta</Link> ou <Link to="/cadastro">crie uma conta</Link>.</p>}
      {user && <form className="review-form" onSubmit={(event) => { event.preventDefault(); if (rating && (!includePerception || perceptionComplete)) save.mutate() }}>
        <fieldset><legend>Sua avaliação geral</legend><div className="star-input" aria-label="Escolha uma nota de 1 a 5 estrelas">{[1, 2, 3, 4, 5].map((value) => <button key={value} type="button" className={value <= rating ? 'selected' : ''} onClick={() => setRatingOverride(value)} aria-label={`${value} estrela${value > 1 ? 's' : ''}`}>★</button>)}</div></fieldset>
        <label>Comentário <span>(opcional)</span><textarea value={comment} maxLength={1000} onChange={(event) => setCommentOverride(event.target.value)} placeholder="Conte como foi sua experiência com o ambiente." /></label>
        <label className="perception-toggle"><input type="checkbox" checked={includePerception} onChange={(event) => setIncludePerceptionOverride(event.target.checked)} /> Responder também ao questionário sobre o ambiente sonoro <span>(opcional)</span></label>
        {includePerception && <fieldset className="perception-questionnaire"><legend>Como foi sua experiência sonora?</legend><p className="form-note">São relatos pessoais, não medições acústicas. Em todas as perguntas, “excelente” representa uma experiência mais favorável.</p>
          <PerceptionQuestion id="intensity" label="Como você avalia seu conforto em relação à intensidade sonora?" value={perception.intensityComfortRating} onChange={(value) => setPerceptionOverride({ ...perception, intensityComfortRating: value })} />
          <PerceptionQuestion id="predictability" label="Como você avalia a previsibilidade dos sons no ambiente?" value={perception.soundPredictabilityRating} onChange={(value) => setPerceptionOverride({ ...perception, soundPredictabilityRating: value })} />
          <PerceptionQuestion id="repetitive" label="Como você avalia seu conforto em relação a sons repetitivos?" value={perception.repetitiveSoundComfortRating} onChange={(value) => setPerceptionOverride({ ...perception, repetitiveSoundComfortRating: value })} />
          <PerceptionQuestion id="conversation" label="Como você avalia a facilidade para conversar apesar do ruído de fundo?" value={perception.conversationEaseRating} onChange={(value) => setPerceptionOverride({ ...perception, conversationEaseRating: value })} />
          <label>Data aproximada da visita <span>(opcional)</span><input type="date" max={today} value={perception.visitDate} onChange={(event) => setPerceptionOverride({ ...perception, visitDate: event.target.value })} /></label>
          <label className="research-consent"><input type="checkbox" checked={perception.researchConsent} onChange={(event) => setPerceptionOverride({ ...perception, researchConsent: event.target.checked })} /> Autorizo o uso anonimizado destas respostas para análises exploratórias do ACES. Isso não afeta a publicação da minha avaliação.</label>
        </fieldset>}
        <button type="submit" disabled={!rating || save.isPending || (includePerception && !perceptionComplete)}>{save.isPending ? 'Salvando…' : 'Publicar avaliação'}</button>
        {save.isError && <p className="error">{save.error.message}</p>}{includePerception && !perceptionComplete && <p className="error">Responda às quatro perguntas ou desmarque o questionário.</p>}
        <p className="form-note">Uma nova publicação atualiza sua avaliação anterior deste local.</p>
      </form>}
    </section>

    <section className="reviews-list"><h2>Avaliações da comunidade</h2>{data.reviews.length === 0 && <p>Ainda não há avaliações publicadas para este local.</p>}
      {data.reviews.map((review) => <article className="review-card" key={review.id}><div><strong>{review.authorDisplayName}</strong><StarRating rating={review.rating} /></div>{review.comment && <p>{review.comment}</p>}<time dateTime={review.createdAt}>{new Intl.DateTimeFormat('pt-BR', { dateStyle: 'medium' }).format(new Date(review.createdAt))}</time></article>)}
    </section>
  </main>
}

function PerceptionQuestion({ id, label, value, onChange }: { id: string, label: string, value: PerceptualRating | 0, onChange: (value: PerceptualRating) => void }) {
  return <fieldset className="perception-question"><legend>{label}</legend><div className="likert-options">{(['Péssimo', 'Ruim', 'Normal', 'Bom', 'Excelente'] as const).map((text, index) => {
    const rating = (index + 1) as PerceptualRating
    return <label key={text}><input type="radio" name={id} checked={value === rating} onChange={() => onChange(rating)} /> {text}</label>
  })}</div></fieldset>
}

function PerceptualPublicSummary({ summary }: { summary: PerceptualSummary }) {
  return <section className="perceptual-summary" aria-labelledby="perceptual-summary-title"><p className="section-label">Relatos sobre o ambiente sonoro</p><h2 id="perceptual-summary-title">Resumo da comunidade</h2>
    {!summary.available && <p>Ainda não há respostas suficientes para exibir um resumo. São necessárias ao menos cinco respostas completas; relatos individuais não são publicados.</p>}
    {summary.available && <><p>Resumo de {summary.responseCount} respostas completas. São percepções da comunidade e não substituem medições acústicas.</p><div className="perceptual-summary-grid"><SummaryCard label="Conforto com a intensidade" value={summary.intensityComfort!.averageRating} /><SummaryCard label="Previsibilidade dos sons" value={summary.soundPredictability!.averageRating} /><SummaryCard label="Conforto com sons repetitivos" value={summary.repetitiveSoundComfort!.averageRating} /><SummaryCard label="Facilidade para conversar" value={summary.conversationEase!.averageRating} /></div></>}
  </section>
}

function SummaryCard({ label, value }: { label: string, value: number }) { return <article><span>{label}</span><strong>{ratingLabel(value)}</strong><small>Média: {value.toFixed(1)} de 5</small></article> }
function ratingLabel(value: number) { return ['Péssimo', 'Ruim', 'Normal', 'Bom', 'Excelente'][Math.max(0, Math.min(4, Math.round(value) - 1))] }

function toPerceptionForm(perception: PerceptualAssessment | null | undefined): PerceptionForm {
  return perception ? {
    intensityComfortRating: perception.intensityComfortRating, soundPredictabilityRating: perception.soundPredictabilityRating,
    repetitiveSoundComfortRating: perception.repetitiveSoundComfortRating, conversationEaseRating: perception.conversationEaseRating,
    visitDate: perception.visitDate ?? '', researchConsent: perception.researchConsent,
  } : emptyPerception
}

export function StarRating({ rating }: { rating: number }) { return <span className="stars" aria-label={`${rating} de 5 estrelas`}>{[1, 2, 3, 4, 5].map((value) => <span key={value} aria-hidden="true" className={value <= rating ? 'filled' : ''}>★</span>)}</span> }
