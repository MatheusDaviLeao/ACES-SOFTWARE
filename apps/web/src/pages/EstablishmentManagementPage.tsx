import { useMutation } from '@tanstack/react-query'
import type { CreateEstablishmentRequest } from '@aces/shared'
import { Link } from 'react-router'
import { useState } from 'react'
import { createEstablishment } from '../services/api'
import { useAuth } from '../auth/useAuth'

const initial: CreateEstablishmentRequest = { name: '', description: '', address: '', category: '' }

export function EstablishmentManagementPage() {
  const { token, user, logout } = useAuth()
  const [place, setPlace] = useState<CreateEstablishmentRequest>(initial)
  const create = useMutation({ mutationFn: () => createEstablishment(token!, place), onSuccess: () => setPlace(initial) })
  return <main className="page">
    <nav className="top-nav"><Link to="/">← Aplicativo</Link><span>{user?.displayName} · <button className="text-button" onClick={logout}>Sair</button></span></nav>
    <p className="eyebrow">Administração</p><h1>Gerenciar locais</h1>
    <p className="intro">Adicione locais ao catálogo público. As avaliações e os relatos serão inseridos pela comunidade.</p>
    <form className="auth-form" onSubmit={(event) => { event.preventDefault(); create.mutate() }}>
      <label>Nome<input required maxLength={160} value={place.name} onChange={(event) => setPlace({ ...place, name: event.target.value })} /></label>
      <label>Categoria<input maxLength={80} value={place.category} onChange={(event) => setPlace({ ...place, category: event.target.value })} /></label>
      <label>Endereço<input maxLength={240} value={place.address} onChange={(event) => setPlace({ ...place, address: event.target.value })} /></label>
      <label>Descrição<textarea maxLength={600} value={place.description} onChange={(event) => setPlace({ ...place, description: event.target.value })} /></label>
      <button type="submit" disabled={create.isPending}>{create.isPending ? 'Adicionando…' : 'Adicionar local'}</button>
      {create.isSuccess && <p>Local “{create.data.name}” adicionado.</p>}
      {create.isError && <p className="error">{create.error.message}</p>}
    </form>
  </main>
}
