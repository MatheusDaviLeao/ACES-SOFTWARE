import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { useAuth } from '../auth/useAuth'
import { ThemeSwitcher } from './ThemeSwitcher'
import acesLogo from '../assets/landing/logo-aces2.png'

export function AppShell({ children }: { children: ReactNode }) {
  const { user, logout } = useAuth()
  const canViewTechnicalPanel = user?.role === 'ANALYST' || user?.role === 'ADMIN'
  const canModerate = user?.role === 'MODERATOR' || user?.role === 'ADMIN'
  const isAdmin = user?.role === 'ADMIN'
  return <div className="app-shell">
    <a className="skip-link" href="#main-content">Pular para o conteúdo</a>
    <header className="site-header">
      <div className="site-header-inner">
        <Link className="brand" to="/" aria-label="ACES2 — página inicial">
          <img className="brand-mark" src={acesLogo} alt="" aria-hidden="true" />
          <strong>ACES2</strong>
        </Link>
        <nav className="site-nav" aria-label="Navegação principal">
          {user && <Link to="/">Locais</Link>}
          {user?.role === 'USER' && <Link to="/perfil">Perfil</Link>}
          {user?.role === 'ESTABLISHMENT_MANAGER' ? <Link to="/gerenciar-local">Meu local</Link> : null}
          {canViewTechnicalPanel ? <Link to="/dashboard">Painel técnico</Link> : null}
          {canModerate ? <Link to="/moderacao">Moderação</Link> : null}
          {isAdmin ? <Link to="/admin/equipe">Equipe</Link> : null}
          {isAdmin ? <Link to="/admin/locais">Gerenciar locais</Link> : null}
          {isAdmin ? <Link to="/admin/dispositivos">Dispositivos</Link> : null}
          {user ? <button type="button" className="header-account" onClick={logout}>Sair <span className="sr-only">da conta de {user.displayName}</span></button> : <Link to="/login">Entrar</Link>}
        </nav>
        <ThemeSwitcher />
      </div>
    </header>
    <div id="main-content" className="site-main">{children}</div>
  </div>
}
