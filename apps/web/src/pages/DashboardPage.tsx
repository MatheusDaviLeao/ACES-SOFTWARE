import { useMutation, useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { Bar, BarChart, CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { useState } from 'react'
import { createDemoSession, getSessionMeasurements } from '../services/api'

export function DashboardPage() {
  const [sessionId, setSessionId] = useState<number | null>(null)
  const createSession = useMutation({
    mutationFn: createDemoSession,
    onSuccess: (session) => setSessionId(session.sessionId),
  })
  const measurements = useQuery({
    queryKey: ['session-measurements', sessionId],
    queryFn: () => getSessionMeasurements(sessionId!),
    enabled: sessionId !== null,
  })

  const latest = measurements.data?.measurements.at(-1)
  const timeSeries = measurements.data?.measurements.map((measurement) => ({
    capturedAt: new Date(measurement.capturedAt).toLocaleTimeString(),
    rmsDbfs: measurement.rmsDbfs,
    peakDbfs: measurement.peakDbfs,
  })) ?? []

  return (
    <main className="page dashboard">
      <Link to="/">← Início</Link>
      <p className="eyebrow">Sessão demonstrativa</p>
      <h1>Dashboard acústico</h1>
      <p>Gere uma janela sintética de 1 kHz para verificar o fluxo API → PostgreSQL → React.</p>

      <button type="button" onClick={() => createSession.mutate()} disabled={createSession.isPending}>
        {createSession.isPending ? 'Gerando…' : 'Gerar sessão sintética'}
      </button>
      {createSession.isError && <p className="error">Não foi possível criar a sessão. Confirme que o backend está em execução no perfil dev.</p>}

      {measurements.isPending && <p>Carregando métricas…</p>}
      {measurements.isError && <p className="error">Não foi possível carregar os dados da sessão.</p>}

      {measurements.data && latest && (
        <>
          <section className="status">
            <h2>Sessão #{measurements.data.sessionId}</h2>
            <p>Estado: {measurements.data.status} · Taxa: {measurements.data.sampleRateHz} Hz</p>
            <p>Dados sintéticos: {latest.synthetic ? 'sim' : 'não'} · Calibrados: {latest.calibrated ? 'sim' : 'não'} · Qualidade: {latest.quality}</p>
            <p>RMS: {latest.rms.toFixed(4)} ({formatDbfs(latest.rmsDbfs)}) · Pico: {latest.peak.toFixed(4)} ({formatDbfs(latest.peakDbfs)})</p>
          </section>

          <section className="chart-card">
            <h2>RMS e pico por janela</h2>
            <ResponsiveContainer width="100%" height={280}>
              <LineChart data={timeSeries}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey="capturedAt" />
                <YAxis unit=" dBFS" />
                <Tooltip />
                <Line type="monotone" dataKey="rmsDbfs" name="RMS" stroke="#166534" />
                <Line type="monotone" dataKey="peakDbfs" name="Pico" stroke="#a16207" />
              </LineChart>
            </ResponsiveContainer>
          </section>

          <section className="chart-card">
            <h2>Potência digital por banda</h2>
            <ResponsiveContainer width="100%" height={280}>
              <BarChart data={latest.bands}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey="name" />
                <YAxis />
                <Tooltip />
                <Bar dataKey="power" name="Potência" fill="#166534" />
              </BarChart>
            </ResponsiveContainer>
          </section>
          <p className="disclaimer">dBFS é uma medida digital relativa. Estes dados são sintéticos, não calibrados e não representam dB SPL nem certificação de acessibilidade.</p>
        </>
      )}
    </main>
  )
}

function formatDbfs(value: number | null) {
  return value === null ? 'silêncio digital' : `${value.toFixed(2)} dBFS`
}
