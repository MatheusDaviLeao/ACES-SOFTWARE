import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { CreateEstablishmentRequest, EstablishmentSummary } from '@aces/shared'
import { Link } from 'react-router'
import { useRef, useState } from 'react'
import { EstablishmentImageGallery } from '../components/EstablishmentImageGallery'
import { createEstablishment, deleteEstablishment, deleteEstablishmentImage, getEstablishments, updateEstablishmentDescription, uploadEstablishmentImage } from '../services/api'
import { useAuth } from '../auth/useAuth'

const initial: CreateEstablishmentRequest = { name: '', description: '', address: '', category: '' }

function EstablishmentEditor({ place, token }: { place: EstablishmentSummary, token: string }) {
  const client = useQueryClient()
  const fileInput = useRef<HTMLInputElement>(null)
  const [description, setDescription] = useState(place.description ?? '')
  const [selectedImageName, setSelectedImageName] = useState('Nenhuma imagem selecionada')
  const save = useMutation({
    mutationFn: () => updateEstablishmentDescription(token, place.id, { description }),
    onSuccess: (updated) => {
      setDescription(updated.description ?? '')
      client.invalidateQueries({ queryKey: ['establishments'] })
      client.invalidateQueries({ queryKey: ['establishment', place.id] })
    },
  })
  const removeImage = useMutation({
    mutationFn: (imageId: number) => deleteEstablishmentImage(token, place.id, imageId),
    onSuccess: () => {
      client.invalidateQueries({ queryKey: ['establishments'] })
      client.invalidateQueries({ queryKey: ['establishment', place.id] })
    },
  })
  const uploadImage = useMutation({
    mutationFn: (image: File) => uploadEstablishmentImage(token, place.id, image),
    onSuccess: () => {
      setSelectedImageName('Imagem adicionada.')
      client.invalidateQueries({ queryKey: ['establishments'] })
      client.invalidateQueries({ queryKey: ['establishment', place.id] })
    },
  })
  const removeEstablishment = useMutation({
    mutationFn: () => deleteEstablishment(token, place.id),
    onSuccess: () => {
      client.invalidateQueries({ queryKey: ['establishments'] })
      client.invalidateQueries({ queryKey: ['technical-establishments'] })
    },
  })
  const uploadSelectedImage = (event: React.ChangeEvent<HTMLInputElement>) => {
    const image = event.target.files?.[0]
    event.target.value = ''
    if (!image) return
    setSelectedImageName(image.name)
    uploadImage.mutate(image)
  }

  return <article className="manager-section admin-place-editor">
    <div className="place-card-heading"><div><p className="section-label">{place.category ?? 'Local'}</p><h3>{place.name}</h3></div><div className="admin-place-actions"><Link className="plain-link" to={`/locais/${place.id}`}>Ver público</Link><button type="button" className="danger-button" disabled={removeEstablishment.isPending} onClick={() => { if (window.confirm(`Remover o local “${place.name}”? Esta ação não pode ser desfeita.`)) removeEstablishment.mutate() }}>{removeEstablishment.isPending ? 'Removendo…' : 'Remover local'}</button></div></div>
    <form className="review-form" onSubmit={(event) => { event.preventDefault(); save.mutate() }}>
      <label>Resumo público<textarea maxLength={600} value={description} onChange={(event) => setDescription(event.target.value)} placeholder="Descreva o local para a comunidade." /></label>
      <button type="submit" disabled={save.isPending}>{save.isPending ? 'Salvando…' : 'Salvar resumo'}</button>
      {save.isSuccess && <p className="success-message">Resumo salvo.</p>}
      {save.isError && <p className="error">{save.error.message}</p>}
    </form>
    <div className="admin-images">
      <h4>Imagens</h4>
      <p className="form-note">Envie até 8 imagens JPEG, PNG ou WebP de no máximo 10 MB.</p>
      <div className="image-upload-controls">
        <input ref={fileInput} className="sr-only" type="file" accept="image/jpeg,image/png,image/webp" onChange={uploadSelectedImage} />
        <button type="button" onClick={() => fileInput.current?.click()} disabled={uploadImage.isPending || place.images.length >= 8}>{uploadImage.isPending ? 'Enviando…' : 'Adicionar imagem'}</button>
        <p className="file-name" aria-live="polite">{selectedImageName}</p>
      </div>
      {place.images.length === 0 ? <p className="form-note">Nenhuma imagem cadastrada.</p> : <EstablishmentImageGallery establishmentId={place.id} establishmentName={place.name} images={place.images} onRemove={(imageId) => removeImage.mutate(imageId)} isRemoving={removeImage.isPending} />}
      {uploadImage.isError && <p className="error">{uploadImage.error.message}</p>}
      {removeImage.isError && <p className="error">{removeImage.error.message}</p>}
    </div>
    {removeEstablishment.isError && <p className="error">{removeEstablishment.error.message}</p>}
  </article>
}

export function EstablishmentManagementPage() {
  const { token, user, logout } = useAuth()
  const client = useQueryClient()
  const [place, setPlace] = useState<CreateEstablishmentRequest>(initial)
  const places = useQuery({ queryKey: ['establishments'], queryFn: getEstablishments })
  const create = useMutation({
    mutationFn: () => createEstablishment(token!, place),
    onSuccess: () => {
      setPlace(initial)
      client.invalidateQueries({ queryKey: ['establishments'] })
    },
  })
  return <main className="page">
    <nav className="top-nav"><Link to="/">← Aplicativo</Link><span>{user?.displayName} · <button className="text-button" onClick={logout}>Sair</button></span></nav>
    <p className="eyebrow">Administração</p><h1>Gerenciar locais</h1>
    <p className="intro">Adicione locais ao catálogo e mantenha seus resumos e imagens atualizados.</p>
    <section className="manager-section">
      <h2>Adicionar local</h2>
      <form className="auth-form" onSubmit={(event) => { event.preventDefault(); create.mutate() }}>
        <label>Nome<input required maxLength={160} value={place.name} onChange={(event) => setPlace({ ...place, name: event.target.value })} /></label>
        <label>Categoria<input maxLength={80} value={place.category} onChange={(event) => setPlace({ ...place, category: event.target.value })} /></label>
        <label>Endereço<input maxLength={240} value={place.address} onChange={(event) => setPlace({ ...place, address: event.target.value })} /></label>
        <label>Descrição<textarea maxLength={600} value={place.description} onChange={(event) => setPlace({ ...place, description: event.target.value })} /></label>
        <button type="submit" disabled={create.isPending}>{create.isPending ? 'Adicionando…' : 'Adicionar local'}</button>
        {create.isSuccess && <p className="success-message">Local “{create.data.name}” adicionado.</p>}
        {create.isError && <p className="error">{create.error.message}</p>}
      </form>
    </section>
    <section className="manager-section">
      <h2>Locais cadastrados</h2>
      {places.isPending && <p>Carregando locais…</p>}
      {places.isError && <p className="error">{places.error.message}</p>}
      {places.data?.map((establishment) => <EstablishmentEditor key={establishment.id} place={establishment} token={token!} />)}
    </section>
  </main>
}
