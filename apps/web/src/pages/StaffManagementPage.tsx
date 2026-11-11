import { useMutation, useQuery } from '@tanstack/react-query'
import type { CreateStaffUserRequest } from '@aces/shared'
import { Link } from 'react-router'
import { useState } from 'react'
import { createStaffUser, getEstablishments } from '../services/api'
import { useAuth } from '../auth/useAuth'
import { PasswordField } from '../components/PasswordField'

const initial: CreateStaffUserRequest = { email: '', displayName: '', password: '', role: 'MODERATOR', establishmentId: undefined }

export function StaffManagementPage() {
  const { token, user, logout } = useAuth()
  const [form, setForm] = useState<CreateStaffUserRequest>(initial)
  const establishments = useQuery({ queryKey: ['establishments'], queryFn: getEstablishments })
  const create = useMutation({ mutationFn: () => createStaffUser(token!, form), onSuccess: () => setForm(initial) })
  return <main className="page">
    <nav className="top-nav"><Link to="/">← Aplicativo</Link><span>{user?.displayName} · <button className="text-button" onClick={logout}>Sair</button></span></nav>
    <p className="eyebrow">Administração</p><h1>Gerenciar equipe</h1>
    <p className="intro">Crie contas internas e vincule cada gerente ao estabelecimento que ele poderá administrar.</p>
    <form className="auth-form" onSubmit={(event) => { event.preventDefault(); create.mutate() }}>
      <label>Nome de exibição<input required maxLength={80} value={form.displayName} onChange={(event) => setForm({ ...form, displayName: event.target.value })} /></label>
      <label>E-mail<input required type="email" maxLength={254} value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} /></label>
      <PasswordField label="Senha inicial" value={form.password} onChange={(password) => setForm({ ...form, password })} autoComplete="new-password" />
      <label>Papel<select value={form.role} onChange={(event) => setForm({ ...form, role: event.target.value as CreateStaffUserRequest['role'], establishmentId: undefined })}><option value="ESTABLISHMENT_MANAGER">Gerente de estabelecimento</option><option value="MODERATOR">Moderador</option><option value="ANALYST">Analista</option><option value="ADMIN">Administrador</option></select></label>
      {form.role === 'ESTABLISHMENT_MANAGER' && <label>Local administrado<select required value={form.establishmentId ?? ''} onChange={(event) => setForm({ ...form, establishmentId: Number(event.target.value) || undefined })}><option value="">Selecione um local</option>{establishments.data?.map((place) => <option key={place.id} value={place.id}>{place.name}</option>)}</select></label>}
      {form.role === 'ESTABLISHMENT_MANAGER' && establishments.isError && <p className="error">Não foi possível carregar os locais para o vínculo.</p>}
      <button type="submit" disabled={create.isPending || (form.role === 'ESTABLISHMENT_MANAGER' && !form.establishmentId)}>{create.isPending ? 'Criando…' : 'Criar conta interna'}</button>
      {create.isSuccess && <p>Conta criada para {create.data.displayName}.</p>}
      {create.isError && <p className="error">{create.error.message}</p>}
    </form>
  </main>
}
