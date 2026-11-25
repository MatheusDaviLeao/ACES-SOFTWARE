import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { getEstablishments } from '../services/api'
import { useAuth } from '../auth/useAuth'
import library from '../assets/landing/biblioteca.webp'
import bakery from '../assets/landing/padaria.webp'
import classroom from '../assets/landing/sala-aula.webp'
import soundWave from '../assets/landing/onda-sonora.svg'
import backgroundWaves from '../assets/landing/ondas-fundo.svg'

const highlights = [
  ['Caracterização objetiva', 'Intensidade, variações e frequências do ambiente.'],
  ['Relatos voluntários', 'Avaliações e comentários das pessoas que frequentam cada local.'],
  ['Informação clara', 'Explore os locais e compartilhe sua experiência'],
]

export function HomePage() {
  const establishments = useQuery({ queryKey: ['establishments'], queryFn: getEstablishments })
  const { user } = useAuth()

  return <main className={`page landing-page${user ? ' landing-page-signed-in' : ''}`}>
    {!user && <section className="landing-hero" aria-labelledby="landing-title">
      <img className="landing-background-wave" src={backgroundWaves} alt="" aria-hidden="true" />
      <div className="landing-copy">
        <h1 id="landing-title">Encontre lugares agradáveis para frequentar</h1>
        <p className="landing-description">o ACES reúne avaliações e medições sonoras de ambientes para te indicar as melhores experiências</p>
        <div className="landing-actions"><a className="link-button" href="#locais">Explorar locais</a></div>
        <div className="landing-highlights">
          {highlights.map(([title, description]) => <article key={title}><span aria-hidden="true" className="landing-highlight-icon">⌁</span><h2>{title}</h2><p>{description}</p></article>)}
        </div>
      </div>
      <div className="landing-visual" aria-label="Ilustrações de ambientes cotidianos">
        <div className="landing-scene landing-scene-bakery"><img src={bakery} alt="Padaria" /></div>
        <div className="landing-scene landing-scene-library"><img src={library} alt="Biblioteca" /></div>
        <div className="landing-scene landing-scene-classroom"><img src={classroom} alt="Sala de aula" /></div>
        <img className="landing-sound-wave" src={soundWave} alt="" aria-hidden="true" />
      </div>
    </section>}

    {!user && <section className="landing-account" aria-label="Ações da conta"><p>Entre para avaliar os locais e compartilhar sua experiência.</p><div className="landing-account-actions"><Link className="link-button" to="/login">Entrar</Link><Link className="secondary-link" to="/cadastro">Criar conta</Link></div></section>}

    <section id="locais" className="landing-catalog" aria-labelledby="places-title">
      <div className="section-heading"><h2 id="places-title" className="landing-catalog-title">Locais</h2></div>
      {establishments.isPending && <p>Carregando locais…</p>}
      {establishments.isError && <p className="error">Não foi possível carregar os locais.</p>}
      {establishments.data?.length === 0 && <div className="empty-state"><h3>Nenhum local disponível</h3><p>Novos locais aparecerão aqui quando forem cadastrados.</p></div>}
      <div className="place-grid place-list">{establishments.data?.map((place) => <Link className="place-card" to={`/locais/${place.id}`} key={place.id} aria-label={`Ver detalhes e avaliações de ${place.name}`}>
        <div className="place-card-heading"><p className="section-label">{place.category ?? 'Local'}</p><span className="place-card-action" aria-hidden="true">Ver local →</span></div>
        {place.images[0] && <img className="place-card-cover" src={`/api/establishments/${place.id}/images/${place.images[0].id}`} alt="" />}
        <h3>{place.name}</h3>
        {place.description && <p className="place-card-description">{place.description}</p>}
        {place.address && <p className="place-card-address">{place.address}</p>}
        <div className="place-card-rating"><strong>{place.averageRating?.toFixed(1) ?? '—'}</strong><span>★ {place.reviewCount === 1 ? '1 avaliação' : `${place.reviewCount} avaliações`}</span></div>
      </Link>)}</div>
    </section>
  </main>
}
