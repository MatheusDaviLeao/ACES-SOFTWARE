import type { AuthResponse, AuthenticatedUser, DemoSessionRequest, HealthResponse, LoginRequest, RegisterRequest, SessionMeasurementsResponse } from '@aces/shared'

export async function getHealth(): Promise<HealthResponse> {
  const response = await fetch('/api/health')
  if (!response.ok) throw new Error('Não foi possível consultar a API.')
  return response.json() as Promise<HealthResponse>
}

export async function createDemoSession(token: string, request?: DemoSessionRequest): Promise<SessionMeasurementsResponse> {
  const response = await fetch('/api/dev/demo/sessions', {
    method: 'POST',
    headers: authenticatedHeaders(token, Boolean(request)),
    body: request ? JSON.stringify(request) : undefined,
  })
  if (!response.ok) {
    const problem = await response.json().catch(() => null) as { detail?: string } | null
    throw new Error(problem?.detail ?? 'Não foi possível gerar a sessão sintética.')
  }
  return response.json() as Promise<SessionMeasurementsResponse>
}

export async function getSessionMeasurements(token: string, sessionId: number): Promise<SessionMeasurementsResponse> {
  const response = await fetch(`/api/internal/sessions/${sessionId}/measurements`, { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error('Não foi possível carregar as métricas da sessão.')
  return response.json() as Promise<SessionMeasurementsResponse>
}

export async function register(request: RegisterRequest): Promise<AuthResponse> {
  return sendAuthRequest('/api/auth/register', request)
}

export async function login(request: LoginRequest): Promise<AuthResponse> {
  return sendAuthRequest('/api/auth/login', request)
}

export async function getCurrentUser(token: string): Promise<AuthenticatedUser> {
  const response = await fetch('/api/auth/me', { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error('Sua sessão expirou. Entre novamente.')
  return response.json() as Promise<AuthenticatedUser>
}

async function sendAuthRequest(url: string, body: LoginRequest | RegisterRequest): Promise<AuthResponse> {
  const response = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível concluir a autenticação.'))
  return response.json() as Promise<AuthResponse>
}

function authenticatedHeaders(token: string, includeJson = false) {
  return {
    Authorization: `Bearer ${token}`,
    ...(includeJson ? { 'Content-Type': 'application/json' } : {}),
  }
}

async function readProblem(response: Response, fallback: string) {
  const problem = await response.json().catch(() => null) as { detail?: string } | null
  return problem?.detail ?? fallback
}
