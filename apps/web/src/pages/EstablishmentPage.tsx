import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useParams } from 'react-router'
import { getEstablishment, saveReview } from '../services/api'
import { useAuth } from '../auth/useAuth'
import { useState } from 'react'

export function EstablishmentPage() {
  const { establishmentId } = useParams()
  const id = Number(establishmentId)
  const place = useQuery({ queryKey: ['establishment', id], queryFn: () => getEstablishment(id), enabled: Number.isSafeInteger(id) && id > 0 })
  const { token, user, logout } = useAuth()
  const client = useQueryClient()
  const [rating, setRating] = useState(0)
  const [comment, setComment] = useState('')
  const save = useMutation({
    mutationFn: () => saveReview(token!, id, { rating, comment }),
    onSuccess: () => {
      setComment('')
      client.invalidateQueries({ queryKey: ['establishment', id] })
      client.invalidateQueries({ queryKey: ['establishments'] })
    },
  })

  if (!Number.isSafeInteger(id) || id <= 0) return <main className="page"><p>Local inválido.</p><Link to="/">Voltar</Link></main>
  if (place.isPending) return <main className="page"><p>Carregando local…</p></main>
  if (place.isError || !place.data) return <main className="page"><p className="error">Não foi possível encontrar este local.</p><Link to="/">Voltar aos locais</Link></main>
  const data = place.data

  return <main className="page place-page">
    <nav className="top-nav"><Link to="/">← Locais</Link>{user && <span>Olá, {user.displayName} · <button className="text-button" onClick={logout}>Sair</button></span>}</nav>
    <p className="eyebrow">{data.category ?? 'Local'}</p>
    <h1>{data.name}</h1>
    {data.description && <p className="intro">{data.description}</p>}
    {data.address && <p className="place-address">{data.address}</p>}
    <section className="rating-overview" aria-label="Resumo das avaliações">
      <strong>{data.averageRating?.toFixed(1) ?? '—'}</strong>
      <div><StarRating rating={Math.round(data.averageRating ?? 0)} /><p>{data.reviewCount === 1 ? '1 avaliação' : `${data.reviewCount} avaliações`}</p></div>
    </section>

    <section className="review-section">
      <h2>Compartilhe sua experiência</h2>
      {!user && <p>Para avaliar este local, <Link to="/login">entre na sua conta</Link> ou <Link to="/cadastro">crie uma conta</Link>.</p>}
      {user && <form className="review-form" onSubmit={(event) => { event.preventDefault(); if (rating) save.mutate() }}>
        <fieldset>
          <legend>Sua avaliação</legend>
          <div className="star-input" aria-label="Escolha uma nota de 1 a 5 estrelas">
            {[1, 2, 3, 4, 5].map((value) => <button key={value} type="button" className={value <= rating ? 'selected' : ''} onClick={() => setRating(value)} aria-label={`${value} estrela${value > 1 ? 's' : ''}`}>★</button>)}
          </div>
        </fieldset>
        <label>Comentário <span>(opcional)</span><textarea value={comment} maxLength={1000} onChange={(event) => setComment(event.target.value)} placeholder="Conte como foi sua experiência com o ambiente." /></label>
        <button type="submit" disabled={!rating || save.isPending}>{save.isPending ? 'Salvando…' : 'Publicar avaliação'}</button>
        {save.isError && <p className="error">{save.error.message}</p>}
        <p className="form-note">Uma nova publicação atualiza sua avaliação anterior deste local.</p>
      </form>}
    </section>

    <section className="reviews-list">
      <h2>Avaliações da comunidade</h2>
      {data.reviews.length === 0 && <p>Ainda não há avaliações publicadas para este local.</p>}
      {data.reviews.map((review) => <article className="review-card" key={review.id}>
        <div><strong>{review.authorDisplayName}</strong><StarRating rating={review.rating} /></div>
        {review.comment && <p>{review.comment}</p>}
        <time dateTime={review.createdAt}>{new Intl.DateTimeFormat('pt-BR', { dateStyle: 'medium' }).format(new Date(review.createdAt))}</time>
      </article>)}
    </section>
  </main>
}

export function StarRating({ rating }: { rating: number }) {
  return <span className="stars" aria-label={`${rating} de 5 estrelas`}>{[1, 2, 3, 4, 5].map((value) => <span key={value} aria-hidden="true" className={value <= rating ? 'filled' : ''}>★</span>)}</span>
}
