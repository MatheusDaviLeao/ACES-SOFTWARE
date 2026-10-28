import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { getHealth } from '../services/api'
import { useAuth } from '../auth/useAuth'

export function HomePage() {
  const health = useQuery({ queryKey: ['health'], queryFn: getHealth })
  const { user, logout } = useAuth()
  return (
    <main className="page">
      <p className="eyebrow">ACES</p>
      <h1>Monitoramento acústico com contexto</h1>
      <p>Base inicial do painel web. As métricas serão digitais e não constituem certificação de acessibilidade ou dB SPL calibrado.</p>
      {user ? <>
        <p>Conectado como <strong>{user.displayName}</strong> ({user.role}). <button className="secondary-button" type="button" onClick={logout}>Sair</button></p>
        {(user.role === 'ANALYST' || user.role === 'ADMIN') && <p><Link className="link-button" to="/dashboard">Abrir painel técnico</Link></p>}
      </> : <p><Link className="link-button" to="/login">Entrar</Link> <Link to="/cadastro">ou criar conta</Link></p>}
      <section className="status" aria-live="polite">
        <h2>Conexão com a API</h2>
        {health.isPending && <p>Verificando backend…</p>}
        {health.isError && <p>Backend indisponível. Inicie o serviço em localhost:8080.</p>}
        {health.data && <p>Backend ativo: {health.data.service}.</p>}
      </section>
    </main>
  )
}
