import { useEffect, useState } from 'react'
import type { EstablishmentImage } from '@aces/shared'
import { establishmentImageUrl } from '../services/api'

export function EstablishmentImageGallery({ establishmentId, establishmentName, images, onRemove, isRemoving = false }: {
  establishmentId: number
  establishmentName: string
  images: EstablishmentImage[]
  onRemove?: (imageId: number) => void
  isRemoving?: boolean
}) {
  const [currentIndex, setCurrentIndex] = useState(0)
  useEffect(() => {
    setCurrentIndex((index) => Math.min(index, Math.max(images.length - 1, 0)))
  }, [images.length])

  if (images.length === 0) return null
  const safeIndex = Math.min(currentIndex, images.length - 1)
  const currentImage = images[safeIndex]
  const hasMultipleImages = images.length > 1
  const showPrevious = () => setCurrentIndex((index) => (index - 1 + images.length) % images.length)
  const showNext = () => setCurrentIndex((index) => (index + 1) % images.length)

  return <section className="establishment-gallery" aria-label={`Imagens de ${establishmentName}`}>
    <img src={establishmentImageUrl(establishmentId, currentImage.id)} alt={`Imagem ${safeIndex + 1} de ${images.length} de ${establishmentName}`} />
    {onRemove && <button className="gallery-remove" type="button" disabled={isRemoving} onClick={() => onRemove(currentImage.id)}>
      {isRemoving ? 'Removendo…' : 'Remover imagem'}
    </button>}
    {hasMultipleImages && <>
      <button className="gallery-arrow gallery-arrow-previous" type="button" onClick={showPrevious} aria-label="Mostrar imagem anterior">←</button>
      <button className="gallery-arrow gallery-arrow-next" type="button" onClick={showNext} aria-label="Mostrar próxima imagem">→</button>
      <p className="gallery-position" aria-live="polite">{safeIndex + 1} de {images.length}</p>
    </>}
  </section>
}
