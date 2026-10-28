import { useMutation } from '@tanstack/react-query'
import type { CreateStaffUserRequest } from '@aces/shared'
import { Link } from 'react-router'
import { useState } from 'react'
import { createStaffUser } from '../services/api'
import { useAuth } from '../auth/useAuth'

const initial: CreateStaffUserRequest = { email: '', displayName: '', password: '', role: 'MODERATOR' }

export function AdminPage() {
  const { token, user, logout } = useAuth()
  const [form, setForm] = useState<CreateStaffUserRequest>(initial)
  const create = useMutation({ mutationFn: () => createStaffUser(token!, form), onSuccess: () => setForm(initial) })
  return <main className="page">
    <nav className="top-nav"><Link to="/">← Aplicativo</Link><span>{user?.displayName} · <button className="text-button" onClick={logout}>Sair</button></span></nav>
    <p className="eyebrow">Administração</p><h1>Adicionar integrante interno</h1>
    <p className="intro">Administradores podem criar contas de moderador, analista ou administrador. Contas de usuários comuns continuam sendo criadas pelo cadastro público.</p>
    <form className="auth-form" onSubmit={(event) => { event.preventDefault(); create.mutate() }}>
      <label>Nome de exibição<input required maxLength={80} value={form.displayName} onChange={(event) => setForm({ ...form, displayName: event.target.value })} /></label>
      <label>E-mail<input required type="email" maxLength={254} value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} /></label>
      <label>Senha inicial<input required type="password" minLength={10} maxLength={72} value={form.password} onChange={(event) => setForm({ ...form, password: event.target.value })} /></label>
      <label>Papel<select value={form.role} onChange={(event) => setForm({ ...form, role: event.target.value as CreateStaffUserRequest['role'] })}><option value="MODERATOR">Moderador</option><option value="ANALYST">Analista</option><option value="ADMIN">Administrador</option></select></label>
      <button type="submit" disabled={create.isPending}>{create.isPending ? 'Criando…' : 'Criar conta interna'}</button>
      {create.isSuccess && <p>Conta criada para {create.data.displayName}.</p>}
      {create.isError && <p className="error">{create.error.message}</p>}
    </form>
  </main>
}
