import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link } from 'react-router'
import { useState } from 'react'
import { getSimulatedVideoEvents, importSimulatedVideo } from '../services/api'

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
  const events = useQuery({ queryKey: ['simulated-video-events'], queryFn: () => getSimulatedVideoEvents(token), refetchInterval: sessionId ? 5_000 : false })
  return <section className="technical-section simulated-video-panel"><p className="section-label">Administrador</p><h2>Enviar vídeo simulado</h2><p>O áudio é convertido em uma sessão simulada e alimenta os mesmos indicadores DSP. O vídeo é apagado após o processamento.</p>
    <label className="secondary-button video-upload-button">Selecionar vídeo<input type="file" accept="video/*" onChange={(event) => { const file = event.target.files?.[0]; if (file) upload.mutate(file); event.currentTarget.value = '' }} /></label>
    {upload.isPending && <p>Enviando vídeo…</p>}{upload.isError && <p className="error">{upload.error.message}</p>}
    {message && <p className="success-message">{message}</p>}
    {sessionId && <Link className="link-button" to={`#dashboards-simulados`}>Ver dashboards abaixo</Link>}
    <div className="admin-sound-events-heading"><h3>Eventos classificados</h3><button type="button" className="secondary-button" onClick={() => events.refetch()}>Atualizar</button></div>
    {events.data?.length === 0 && <p className="form-note">Nenhum evento classificado ainda.</p>}
    <div className="sound-event-list">{events.data?.map((event) => <article key={event.id} className="sound-event-card"><p className="section-label">{event.displayGroup}</p><strong>{event.description}</strong><small>Ocorrido das {formatEventTime(event.startedAt)} às {formatEventTime(event.endedAt)} · duração aproximada: {event.durationSeconds.toFixed(1)} s</small></article>)}</div>
  </section>
}

function formatEventTime(timestamp: string) {
  return new Intl.DateTimeFormat('pt-BR', { hour: '2-digit', minute: '2-digit', second: '2-digit' }).format(new Date(timestamp))
}
