import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { useAuth } from '../auth/useAuth'
import { ThemeSwitcher } from './ThemeSwitcher'
import acesLogo from '../assets/landing/logo-aces2.png'

export function AppShell({ children }: { children: ReactNode }) {
  const { user, logout } = useAuth()
  return <div className="app-shell">
    <a className="skip-link" href="#main-content">Pular para o conteúdo</a>
    <header className="site-header">
      <div className="site-header-inner">
        <Link className="brand" to="/" aria-label="ACES — página inicial">
          <img className="brand-mark" src={acesLogo} alt="" aria-hidden="true" />
          <span><strong>ACES</strong><small>Caracterização acústica</small></span>
        </Link>
        <nav className="site-nav" aria-label="Navegação principal">
          {user && <Link to="/">Locais</Link>}
          {user?.role === 'ESTABLISHMENT_MANAGER' ? <Link to="/gerenciar-local">Meu local</Link> : null}
          {user?.role === 'ANALYST' || user?.role === 'ADMIN' ? <Link to="/dashboard">Painel técnico</Link> : null}
          {user ? <button type="button" className="header-account" onClick={logout}>Sair <span className="sr-only">da conta de {user.displayName}</span></button> : <Link to="/login">Entrar</Link>}
        </nav>
        <ThemeSwitcher />
      </div>
    </header>
    <div id="main-content" className="site-main">{children}</div>
  </div>
}
