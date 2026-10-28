import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { getHealth } from '../services/api'

export function HomePage() {
  const health = useQuery({ queryKey: ['health'], queryFn: getHealth })
  return (
    <main className="page">
      <p className="eyebrow">ACES</p>
      <h1>Monitoramento acústico com contexto</h1>
      <p>Base inicial do painel web. As métricas serão digitais e não constituem certificação de acessibilidade ou dB SPL calibrado.</p>
      <p><Link className="link-button" to="/dashboard">Abrir dashboard de demonstração</Link></p>
      <section className="status" aria-live="polite">
        <h2>Conexão com a API</h2>
        {health.isPending && <p>Verificando backend…</p>}
        {health.isError && <p>Backend indisponível. Inicie o serviço em localhost:8080.</p>}
        {health.data && <p>Backend ativo: {health.data.service}.</p>}
      </section>
    </main>
  )
}
