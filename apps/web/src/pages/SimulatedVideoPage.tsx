import { Link } from 'react-router'
import { useState } from 'react'
import { useAuth } from '../auth/useAuth'
import { AcousticOverviewPanel } from '../components/AcousticOverviewPanel'
import { SimulatedVideoPanel } from '../components/SimulatedVideoPanel'
import { DashboardPage } from './DashboardPage'

export function SimulatedVideoPage() {
  const { token, user, logout } = useAuth()
  const [sessionId, setSessionId] = useState<number | null>(null)
  return <main className="page technical-page">
    <nav className="top-nav"><Link to="/dashboard">← Painel técnico</Link><span>{user?.displayName} · <button className="text-button" onClick={logout}>Sair</button></span></nav>
    <p className="eyebrow">Painel técnico</p><h1>Vídeo simulado</h1><p className="intro">Área independente para validar o processamento. Nenhum vídeo, sessão ou evento é associado a um local real.</p>
    <SimulatedVideoPanel token={token!} onImported={setSessionId} />
    {sessionId && <section id="dashboards-simulados" className="simulated-dashboards"><DashboardPage readOnlySessionId={sessionId} backTo="/dashboard/simulacao" embedded /></section>}
    <AcousticOverviewPanel token={token!} simulated />
  </main>
}
