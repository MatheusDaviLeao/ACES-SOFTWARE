import { useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { useAuth } from '../auth/useAuth'
import { PasswordField } from '../components/PasswordField'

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
    <h1>{registering ? 'Criar conta' : 'Entrar'}</h1>
    <form className="auth-form" onSubmit={submit}>
      {registering && <label>Nome público<input value={displayName} onChange={(event) => setDisplayName(event.target.value)} minLength={2} maxLength={80} required autoComplete="name" /></label>}
      <label>E-mail<input type="email" value={email} onChange={(event) => setEmail(event.target.value)} required autoComplete="email" /></label>
      <PasswordField value={password} onChange={setPassword} autoComplete={registering ? 'new-password' : 'current-password'} />
      {error && <p className="error" role="alert">{error}</p>}
      <button type="submit" disabled={isSubmitting}>{isSubmitting ? 'Enviando…' : registering ? 'Criar conta' : 'Entrar'}</button>
    </form>
    {registering ? <Link className="link-button auth-register-link" to="/login">Login</Link> : <Link className="link-button auth-register-link" to="/cadastro">Criar conta</Link>}
  </main>
}
