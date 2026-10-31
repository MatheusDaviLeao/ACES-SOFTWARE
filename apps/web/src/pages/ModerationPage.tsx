import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { ReviewStatus } from '@aces/shared'
import { Link } from 'react-router'
import { useState } from 'react'
import { getEstablishments, getManagedUsers, getReviewsForModeration, moderateReview, updateManagedUserStatus } from '../services/api'
import { useAuth } from '../auth/useAuth'
import { StarRating } from './EstablishmentPage'

export function ModerationPage() {
  const { token, user, logout } = useAuth()
  const client = useQueryClient()
  const [placeId, setPlaceId] = useState('')
  const [rating, setRating] = useState('')
  const [author, setAuthor] = useState('')
  const [accountQuery, setAccountQuery] = useState('')
  const places = useQuery({ queryKey: ['establishments'], queryFn: getEstablishments })
  const reviews = useQuery({
    queryKey: ['moderation-reviews', placeId, rating, author],
    queryFn: () => getReviewsForModeration(token!, {
      establishmentId: placeId ? Number(placeId) : undefined,
      rating: rating ? Number(rating) : undefined,
      author,
    }),
    enabled: Boolean(token),
  })
  const users = useQuery({
    queryKey: ['managed-users', accountQuery], queryFn: () => getManagedUsers(token!, accountQuery), enabled: Boolean(token),
  })
  const update = useMutation({
    mutationFn: ({ id, status }: { id: number, status: ReviewStatus }) => moderateReview(token!, id, status),
    onSuccess: () => {
      client.invalidateQueries({ queryKey: ['moderation-reviews'] })
      client.invalidateQueries({ queryKey: ['establishment'] })
      client.invalidateQueries({ queryKey: ['establishments'] })
    },
  })
  const updateUser = useMutation({
    mutationFn: ({ id, status }: { id: number, status: 'ACTIVE' | 'SUSPENDED' }) => updateManagedUserStatus(token!, id, status),
    onSuccess: () => client.invalidateQueries({ queryKey: ['managed-users'] }),
  })
  const reviewFiltersActive = Boolean(placeId || rating || author.trim())

  return <main className="page moderation-page">
    <nav className="top-nav"><Link to="/">← Aplicativo</Link><span>{user?.displayName} · <button className="text-button" onClick={logout}>Sair</button></span></nav>
    <p className="eyebrow">Perfil interno</p><h1>Moderação de avaliações</h1>
    <p className="intro">Use os filtros para encontrar avaliações e contas rapidamente. Ocultar ou remover impede a exibição pública, mas preserva o registro para auditoria.</p>
    <section className="moderation-list"><div className="section-heading"><div><p className="section-label">Avaliações</p><h2>Encontrar avaliações</h2></div><p>{reviews.data ? `${reviews.data.length} resultado${reviews.data.length === 1 ? '' : 's'}` : 'Carregando resultados'}</p></div>
      <form className="moderation-filters" onSubmit={(event) => event.preventDefault()}>
        <label>Local<select value={placeId} onChange={(event) => setPlaceId(event.target.value)}><option value="">Todos os locais</option>{places.data?.map((place) => <option key={place.id} value={place.id}>{place.name}</option>)}</select></label>
        <label>Estrelas<select value={rating} onChange={(event) => setRating(event.target.value)}><option value="">Todas</option>{[5, 4, 3, 2, 1].map((value) => <option key={value} value={value}>{value} estrela{value > 1 ? 's' : ''}</option>)}</select></label>
        <label>Usuário ou e-mail<input value={author} onChange={(event) => setAuthor(event.target.value)} placeholder="Buscar autor" /></label>
        {reviewFiltersActive && <button type="button" className="secondary-button" onClick={() => { setPlaceId(''); setRating(''); setAuthor('') }}>Limpar filtros</button>}
      </form>
      {reviews.isPending && <p>Carregando avaliações…</p>}{reviews.isError && <p className="error">{reviews.error.message}</p>}
      {reviews.data?.length === 0 && <p>{reviewFiltersActive ? 'Nenhuma avaliação corresponde aos filtros.' : 'Nenhuma avaliação foi enviada ainda.'}</p>}
      {reviews.data?.map((review) => <article className="moderation-card" key={review.id}>
        <div className="moderation-card-heading"><div><p className="section-label">{review.establishmentName}</p><strong>{review.authorDisplayName}</strong> <small>({review.authorEmail})</small><StarRating rating={review.rating} /></div><span className={`review-status ${review.status.toLowerCase()}`}>{labelForStatus(review.status)}</span></div>
        <p>{review.comment ?? <em>Sem comentário.</em>}</p><div className="moderation-actions"><button type="button" className="secondary-button" disabled={update.isPending || review.status === 'PUBLISHED'} onClick={() => update.mutate({ id: review.id, status: 'PUBLISHED' })}>Publicar</button><button type="button" className="secondary-button" disabled={update.isPending || review.status === 'HIDDEN'} onClick={() => update.mutate({ id: review.id, status: 'HIDDEN' })}>Ocultar</button><button type="button" className="danger-button" disabled={update.isPending || review.status === 'REMOVED'} onClick={() => update.mutate({ id: review.id, status: 'REMOVED' })}>Remover</button></div>
      </article>)}
    </section>
    {update.isError && <p className="error">{update.error.message}</p>}

    <section className="moderation-list"><div className="section-heading"><div><p className="section-label">Contas</p><h2>Encontrar contas</h2></div><p>{users.data ? `${users.data.length} resultado${users.data.length === 1 ? '' : 's'}` : 'Carregando resultados'}</p></div>
      <p>Pesquise por nome ou e-mail. Moderadores podem suspender usuários comuns; administradores também gerenciam contas internas.</p>
      <label className="account-search">Nome ou e-mail<input value={accountQuery} onChange={(event) => setAccountQuery(event.target.value)} placeholder="Ex.: ana ou ana@exemplo.com" /></label>
      {accountQuery && <button type="button" className="secondary-button" onClick={() => setAccountQuery('')}>Limpar busca</button>}
      {users.isPending && <p>Carregando contas…</p>}{users.isError && <p className="error">{users.error.message}</p>}
      {users.data?.length === 0 && <p>Nenhuma conta corresponde à busca.</p>}
      {users.data?.map((managedUser) => <article className="moderation-card" key={managedUser.id}>
        <div className="moderation-card-heading"><div><strong>{managedUser.displayName}</strong> <small>{managedUser.email} · {managedUser.role}</small></div><span className={`review-status ${managedUser.status === 'SUSPENDED' ? 'removed' : ''}`}>{managedUser.status === 'ACTIVE' ? 'Ativa' : 'Suspensa'}</span></div>
        {(user?.role === 'ADMIN' || managedUser.role === 'USER') && managedUser.id !== user?.id && <div className="moderation-actions"><button type="button" className="secondary-button" disabled={updateUser.isPending || managedUser.status === 'ACTIVE'} onClick={() => updateUser.mutate({ id: managedUser.id, status: 'ACTIVE' })}>Reativar</button><button type="button" className="danger-button" disabled={updateUser.isPending || managedUser.status === 'SUSPENDED'} onClick={() => updateUser.mutate({ id: managedUser.id, status: 'SUSPENDED' })}>Suspender</button></div>}
      </article>)}
      {updateUser.isError && <p className="error">{updateUser.error.message}</p>}
    </section>
  </main>
}

function labelForStatus(status: ReviewStatus) { return ({ PUBLISHED: 'Publicada', HIDDEN: 'Oculta', REMOVED: 'Removida' })[status] }
