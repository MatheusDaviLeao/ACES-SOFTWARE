import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { useAuth } from '../auth/useAuth'
import { ContributionProfile } from '../components/ContributionProfile'
import { getContributionSummary } from '../services/api'

export function ProfilePage() {
  const { token, user } = useAuth()
  const contributions = useQuery({
    queryKey: ['contribution-summary', user?.id],
    queryFn: () => getContributionSummary(token!),
    enabled: Boolean(token) && user?.role === 'USER',
  })

  return <main className="page profile-page">
    <nav className="top-nav"><Link to="/">← Locais</Link></nav>
    <p className="eyebrow">Perfil</p>
    <h1>Suas contribuições</h1>
    <p className="intro">Acompanhe suas avaliações publicadas e o seu progresso na comunidade ACES.</p>
    {contributions.isPending && <p>Carregando contribuições…</p>}
    {contributions.isError && <p className="error">Não foi possível carregar suas contribuições.</p>}
    {contributions.data && <ContributionProfile summary={contributions.data} />}
  </main>
}
