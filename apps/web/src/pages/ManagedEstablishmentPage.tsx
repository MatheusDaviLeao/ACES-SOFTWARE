import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link } from 'react-router'
import { useRef, useState } from 'react'
import { EstablishmentImageGallery } from '../components/EstablishmentImageGallery'
import { deleteManagedEstablishmentImage, getManagedEstablishment, updateManagedEstablishment, uploadManagedEstablishmentImage } from '../services/api'
import { useAuth } from '../auth/useAuth'

export function ManagedEstablishmentPage() {
  const { token, user, logout } = useAuth()
  const client = useQueryClient()
  const place = useQuery({ queryKey: ['managed-establishment'], queryFn: () => getManagedEstablishment(token!), enabled: Boolean(token) })
  const [description, setDescription] = useState<string | null>(null)
  const [selectedImageName, setSelectedImageName] = useState('Nenhuma imagem selecionada')
  const fileInput = useRef<HTMLInputElement>(null)
  const saveDescription = useMutation({
    mutationFn: () => updateManagedEstablishment(token!, { description: description ?? place.data?.description ?? '' }),
    onSuccess: (data) => {
      setDescription(data.description ?? '')
      client.setQueryData(['managed-establishment'], data)
      client.invalidateQueries({ queryKey: ['establishments'] })
      client.invalidateQueries({ queryKey: ['establishment', data.id] })
    },
  })
  const uploadImage = useMutation({
    mutationFn: (image: File) => uploadManagedEstablishmentImage(token!, image),
    onSuccess: () => {
      setSelectedImageName('Imagem adicionada.')
      client.invalidateQueries({ queryKey: ['managed-establishment'] })
      client.invalidateQueries({ queryKey: ['establishments'] })
      if (place.data) client.invalidateQueries({ queryKey: ['establishment', place.data.id] })
    },
  })
  const removeImage = useMutation({
    mutationFn: (imageId: number) => deleteManagedEstablishmentImage(token!, imageId),
    onSuccess: () => {
      client.invalidateQueries({ queryKey: ['managed-establishment'] })
      client.invalidateQueries({ queryKey: ['establishments'] })
      if (place.data) client.invalidateQueries({ queryKey: ['establishment', place.data.id] })
    },
  })

  const selectImage = () => fileInput.current?.click()
  const uploadSelectedImage = (event: React.ChangeEvent<HTMLInputElement>) => {
    const image = event.target.files?.[0]
    event.target.value = ''
    if (!image) return
    setSelectedImageName(image.name)
    uploadImage.mutate(image)
  }

  if (place.isPending) return <main className="page"><p>Carregando seu local…</p></main>
  if (place.isError || !place.data) return <main className="page"><p className="error">{place.error?.message ?? 'Não foi possível carregar o local.'}</p></main>
  const data = place.data
  const currentDescription = description ?? data.description ?? ''

  return <main className="page manager-page">
    <nav className="top-nav"><Link to={`/locais/${data.id}`}>← Ver local público</Link><span>{user?.displayName} · <button className="text-button" onClick={logout}>Sair</button></span></nav>
    <p className="eyebrow">Gerenciamento do estabelecimento</p><h1>{data.name}</h1>
    <p className="intro">O nome do local é administrado pelo ACES. Você pode atualizar a descrição e as imagens exibidas ao público.</p>
    <section className="manager-section">
      <h2>Descrição</h2>
      <form className="review-form" onSubmit={(event) => { event.preventDefault(); saveDescription.mutate() }}>
        <label>Descrição pública<textarea maxLength={600} value={currentDescription} onChange={(event) => setDescription(event.target.value)} placeholder="Descreva o local, seus serviços e informações úteis." /></label>
        <button type="submit" disabled={saveDescription.isPending}>{saveDescription.isPending ? 'Salvando…' : 'Salvar descrição'}</button>
        {saveDescription.isSuccess && <p className="success-message">Descrição salva.</p>}
        {saveDescription.isError && <p className="error">{saveDescription.error.message}</p>}
      </form>
    </section>
    <section className="manager-section">
      <h2>Imagens do local</h2>
      <p className="form-note">Envie até 8 imagens JPEG, PNG ou WebP de no máximo 10 MB. A primeira imagem aparece como capa no catálogo.</p>
      <div className="image-upload-controls">
        <input ref={fileInput} className="sr-only" type="file" accept="image/jpeg,image/png,image/webp" onChange={uploadSelectedImage} />
        <button type="button" onClick={selectImage} disabled={uploadImage.isPending || data.images.length >= 8}>{uploadImage.isPending ? 'Enviando…' : 'Adicionar imagem'}</button>
        <p className="file-name" aria-live="polite">{selectedImageName}</p>
      </div>
      {uploadImage.isError && <p className="error">{uploadImage.error.message}</p>}
      {removeImage.isError && <p className="error">{removeImage.error.message}</p>}
      {data.images.length === 0 ? <div className="empty-state"><h3>Nenhuma imagem adicionada</h3><p>Envie a primeira imagem para exibi-la no catálogo público.</p></div> : <EstablishmentImageGallery establishmentId={data.id} establishmentName={data.name} images={data.images} onRemove={(imageId) => removeImage.mutate(imageId)} isRemoving={removeImage.isPending} />}
    </section>
  </main>
}
