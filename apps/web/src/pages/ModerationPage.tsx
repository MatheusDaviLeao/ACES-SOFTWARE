import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { ReviewStatus } from '@aces/shared'
import { Link } from 'react-router'
import { getManagedUsers, getReviewsForModeration, moderateReview, updateManagedUserStatus } from '../services/api'
import { useAuth } from '../auth/useAuth'
import { StarRating } from './EstablishmentPage'

export function ModerationPage() {
  const { token, user, logout } = useAuth()
  const client = useQueryClient()
  const reviews = useQuery({ queryKey: ['moderation-reviews'], queryFn: () => getReviewsForModeration(token!), enabled: Boolean(token) })
  const users = useQuery({ queryKey: ['managed-users'], queryFn: () => getManagedUsers(token!), enabled: Boolean(token) })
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
  return <main className="page moderation-page">
    <nav className="top-nav"><Link to="/">← Aplicativo</Link><span>{user?.displayName} · <button className="text-button" onClick={logout}>Sair</button></span></nav>
    <p className="eyebrow">Perfil interno</p>
    <h1>Moderação de avaliações</h1>
    <p className="intro">Ocultar ou remover impede a exibição pública, mas preserva o registro para auditoria.</p>
    {reviews.isPending && <p>Carregando avaliações…</p>}
    {reviews.isError && <p className="error">{reviews.error.message}</p>}
    <section className="moderation-list">
      {reviews.data?.length === 0 && <p>Nenhuma avaliação foi enviada ainda.</p>}
      {reviews.data?.map((review) => <article className="moderation-card" key={review.id}>
        <div className="moderation-card-heading"><div><p className="section-label">{review.establishmentName}</p><strong>{review.authorDisplayName}</strong> <small>({review.authorEmail})</small><StarRating rating={review.rating} /></div><span className={`review-status ${review.status.toLowerCase()}`}>{labelForStatus(review.status)}</span></div>
        <p>{review.comment ?? <em>Sem comentário.</em>}</p>
        <div className="moderation-actions">
          <button type="button" className="secondary-button" disabled={update.isPending || review.status === 'PUBLISHED'} onClick={() => update.mutate({ id: review.id, status: 'PUBLISHED' })}>Publicar</button>
          <button type="button" className="secondary-button" disabled={update.isPending || review.status === 'HIDDEN'} onClick={() => update.mutate({ id: review.id, status: 'HIDDEN' })}>Ocultar</button>
          <button type="button" className="danger-button" disabled={update.isPending || review.status === 'REMOVED'} onClick={() => update.mutate({ id: review.id, status: 'REMOVED' })}>Remover</button>
        </div>
      </article>)}
    </section>
    {update.isError && <p className="error">{update.error.message}</p>}
    <section className="moderation-list">
      <h2>Contas</h2>
      <p>Moderadores podem suspender contas de usuários comuns. Administradores também gerenciam contas internas.</p>
      {users.isError && <p className="error">{users.error.message}</p>}
      {users.data?.map((managedUser) => <article className="moderation-card" key={managedUser.id}>
        <div className="moderation-card-heading"><div><strong>{managedUser.displayName}</strong> <small>{managedUser.email} · {managedUser.role}</small></div><span className={`review-status ${managedUser.status === 'SUSPENDED' ? 'removed' : ''}`}>{managedUser.status === 'ACTIVE' ? 'Ativa' : 'Suspensa'}</span></div>
        {(user?.role === 'ADMIN' || managedUser.role === 'USER') && managedUser.id !== user?.id && <div className="moderation-actions"><button type="button" className="secondary-button" disabled={updateUser.isPending || managedUser.status === 'ACTIVE'} onClick={() => updateUser.mutate({ id: managedUser.id, status: 'ACTIVE' })}>Reativar</button><button type="button" className="danger-button" disabled={updateUser.isPending || managedUser.status === 'SUSPENDED'} onClick={() => updateUser.mutate({ id: managedUser.id, status: 'SUSPENDED' })}>Suspender</button></div>}
      </article>)}
      {updateUser.isError && <p className="error">{updateUser.error.message}</p>}
    </section>
  </main>
}

function labelForStatus(status: ReviewStatus) {
  return ({ PUBLISHED: 'Publicada', HIDDEN: 'Oculta', REMOVED: 'Removida' })[status]
}
