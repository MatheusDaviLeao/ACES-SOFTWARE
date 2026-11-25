import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Link } from 'react-router'
import { useState } from 'react'
import { importSimulatedVideo } from '../services/api'

export function SimulatedVideoPanel({ token, onImported }: { token: string, onImported: (sessionId: number) => void }) {
  const client = useQueryClient()
  const [message, setMessage] = useState<string | null>(null)
  const [sessionId, setSessionId] = useState<number | null>(null)
  const upload = useMutation({
    mutationFn: (file: File) => importSimulatedVideo(token, file),
    onSuccess: (response) => {
      setMessage(response.message); setSessionId(response.sessionId); onImported(response.sessionId)
      client.invalidateQueries({ queryKey: ['simulated-video-overview'] })
    },
  })
  return <section className="technical-section simulated-video-panel"><p className="section-label">Administrador</p><h2>Enviar vídeo simulado</h2><p>O áudio é convertido em uma sessão simulada e alimenta os mesmos indicadores DSP. O vídeo é apagado após o processamento.</p>
    <label className="secondary-button video-upload-button">Selecionar vídeo<input type="file" accept="video/*" onChange={(event) => { const file = event.target.files?.[0]; if (file) upload.mutate(file); event.currentTarget.value = '' }} /></label>
    {upload.isPending && <p>Enviando vídeo…</p>}{upload.isError && <p className="error">{upload.error.message}</p>}
    {message && <p className="success-message">{message}</p>}
    {sessionId && <Link className="link-button" to={`#dashboards-simulados`}>Ver dashboards abaixo</Link>}
  </section>
}
