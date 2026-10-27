export interface HealthResponse {
  status: 'UP'
  service: 'aces-backend'
}

export async function getHealth(): Promise<HealthResponse> {
  const response = await fetch('/api/health')
  if (!response.ok) throw new Error('Não foi possível consultar a API.')
  return response.json() as Promise<HealthResponse>
}
