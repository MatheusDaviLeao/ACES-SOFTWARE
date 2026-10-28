import type { DemoSessionRequest, HealthResponse, SessionMeasurementsResponse } from '@aces/shared'

export async function getHealth(): Promise<HealthResponse> {
  const response = await fetch('/api/health')
  if (!response.ok) throw new Error('Não foi possível consultar a API.')
  return response.json() as Promise<HealthResponse>
}

export async function createDemoSession(request?: DemoSessionRequest): Promise<SessionMeasurementsResponse> {
  const response = await fetch('/api/dev/demo/sessions', {
    method: 'POST',
    headers: request ? { 'Content-Type': 'application/json' } : undefined,
    body: request ? JSON.stringify(request) : undefined,
  })
  if (!response.ok) {
    const problem = await response.json().catch(() => null) as { detail?: string } | null
    throw new Error(problem?.detail ?? 'Não foi possível gerar a sessão sintética.')
  }
  return response.json() as Promise<SessionMeasurementsResponse>
}

export async function getSessionMeasurements(sessionId: number): Promise<SessionMeasurementsResponse> {
  const response = await fetch(`/api/sessions/${sessionId}/measurements`)
  if (!response.ok) throw new Error('Não foi possível carregar as métricas da sessão.')
  return response.json() as Promise<SessionMeasurementsResponse>
}
