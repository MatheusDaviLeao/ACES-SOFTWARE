import { useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { useAuth } from '../auth/useAuth'

type Mode = 'login' | 'register'

export function AuthPage({ mode }: { mode: Mode }) {
  const { user, login, register } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [email, setEmail] = useState('')
  const [displayName, setDisplayName] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const destination = (location.state as { from?: string } | null)?.from ?? '/'

  if (user) return <Navigate to={destination} replace />

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)
    setIsSubmitting(true)
    try {
      if (mode === 'login') await login({ email, password })
      else await register({ email, displayName, password })
      navigate(destination, { replace: true })
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Não foi possível concluir a operação.')
    } finally {
      setIsSubmitting(false)
    }
  }

  const registering = mode === 'register'
  return <main className="page auth-page">
    <Link to="/">← Início</Link>
    <p className="eyebrow">ACES · acesso</p>
    <h1>{registering ? 'Criar conta' : 'Entrar'}</h1>
    <p className="intro">Contas comuns poderão avaliar locais nas próximas etapas. O painel técnico exige o perfil de analista.</p>
    <form className="auth-form" onSubmit={submit}>
      {registering && <label>Nome público<input value={displayName} onChange={(event) => setDisplayName(event.target.value)} minLength={2} maxLength={80} required autoComplete="name" /></label>}
      <label>E-mail<input type="email" value={email} onChange={(event) => setEmail(event.target.value)} required autoComplete="email" /></label>
      <label>Senha<input type="password" value={password} onChange={(event) => setPassword(event.target.value)} minLength={10} maxLength={72} required autoComplete={registering ? 'new-password' : 'current-password'} /></label>
      {error && <p className="error" role="alert">{error}</p>}
      <button type="submit" disabled={isSubmitting}>{isSubmitting ? 'Enviando…' : registering ? 'Criar conta' : 'Entrar'}</button>
    </form>
    <p>{registering ? <>Já possui conta? <Link to="/login">Entrar</Link></> : <>Ainda não possui conta? <Link to="/cadastro">Criar conta</Link></>}</p>
  </main>
}
