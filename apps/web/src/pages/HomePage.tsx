import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { getEstablishments, getHealth } from '../services/api'
import { useAuth } from '../auth/useAuth'

export function HomePage() {
  const health = useQuery({ queryKey: ['health'], queryFn: getHealth })
  const establishments = useQuery({ queryKey: ['establishments'], queryFn: getEstablishments })
  const { user, logout } = useAuth()
  return (
    <main className="page">
      <p className="eyebrow">ACES</p>
      <h1>Encontre locais e compartilhe sua experiência</h1>
      <p className="intro">Avaliações são relatos voluntários da comunidade. As medições acústicas são apresentadas separadamente no painel técnico e não constituem certificação de acessibilidade.</p>
      {user ? <>
        <p>Conectado como <strong>{user.displayName}</strong> ({user.role}). <button className="secondary-button" type="button" onClick={logout}>Sair</button></p>
        {user.role === 'ANALYST' && <p><Link className="link-button" to="/dashboard">Abrir painel técnico</Link></p>}
        {user.role === 'ADMIN' && <p><Link className="link-button" to="/dashboard">Abrir painel técnico</Link> <Link className="link-button secondary-link" to="/moderacao">Moderar comunidade</Link> <Link className="link-button secondary-link" to="/admin">Gerenciar equipe</Link></p>}
        {user.role === 'MODERATOR' && <p><Link className="link-button" to="/moderacao">Moderar avaliações</Link></p>}
      </> : <p><Link className="link-button" to="/login">Entrar</Link> <Link to="/cadastro">ou criar conta</Link></p>}
      <section className="places-section">
        <div className="section-heading"><div><p className="section-label">Comunidade</p><h2>Locais</h2></div><p>Ordenados pelas avaliações publicadas. A ausência de nota não significa que o local seja inadequado.</p></div>
        {establishments.isPending && <p>Carregando locais…</p>}
        {establishments.isError && <p className="error">Não foi possível carregar os locais.</p>}
        <div className="place-grid">{establishments.data?.map((place) => <Link className="place-card" to={`/locais/${place.id}`} key={place.id}><p className="section-label">{place.category ?? 'Local'}</p><h3>{place.name}</h3>{place.description && <p>{place.description}</p>}<strong>{place.averageRating?.toFixed(1) ?? '—'} <span>★ · {place.reviewCount === 1 ? '1 avaliação' : `${place.reviewCount} avaliações`}</span></strong></Link>)}</div>
      </section>
      <section className="status" aria-live="polite">
        <h2>Conexão com a API</h2>
        {health.isPending && <p>Verificando backend…</p>}
        {health.isError && <p>Backend indisponível. Inicie o serviço em localhost:8080.</p>}
        {health.data && <p>Backend ativo: {health.data.service}.</p>}
      </section>
    </main>
  )
}
