import type { AuthResponse, AuthenticatedUser, CreateEstablishmentRequest, CreateStaffUserRequest, DemoSessionRequest, EstablishmentDetails, EstablishmentSummary, HealthResponse, LoginRequest, ManagedUser, ModerationReview, RegisterRequest, ReviewStatus, SessionMeasurementsResponse, UpsertReviewRequest, UserStatus } from '@aces/shared'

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

export async function getEstablishments(): Promise<EstablishmentSummary[]> {
  const response = await fetch('/api/establishments')
  if (!response.ok) throw new Error('Não foi possível carregar os locais.')
  return response.json() as Promise<EstablishmentSummary[]>
}

export async function getEstablishment(establishmentId: number): Promise<EstablishmentDetails> {
  const response = await fetch(`/api/establishments/${establishmentId}`)
  if (!response.ok) throw new Error('Não foi possível carregar este local.')
  return response.json() as Promise<EstablishmentDetails>
}

export async function saveReview(token: string, establishmentId: number, request: UpsertReviewRequest) {
  const response = await fetch(`/api/establishments/${establishmentId}/review`, {
    method: 'PUT', headers: authenticatedHeaders(token, true), body: JSON.stringify(request),
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível salvar sua avaliação.'))
  return response.json()
}

export async function getReviewsForModeration(token: string): Promise<ModerationReview[]> {
  const response = await fetch('/api/moderation/reviews', { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível carregar a fila de moderação.'))
  return response.json() as Promise<ModerationReview[]>
}

export async function moderateReview(token: string, reviewId: number, status: ReviewStatus) {
  const response = await fetch(`/api/moderation/reviews/${reviewId}`, {
    method: 'PATCH', headers: authenticatedHeaders(token, true), body: JSON.stringify({ status }),
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível atualizar a avaliação.'))
  return response.json()
}

export async function getManagedUsers(token: string): Promise<ManagedUser[]> {
  const response = await fetch('/api/moderation/users', { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível carregar os usuários.'))
  return response.json() as Promise<ManagedUser[]>
}

export async function updateManagedUserStatus(token: string, userId: number, status: UserStatus) {
  const response = await fetch(`/api/moderation/users/${userId}/status`, {
    method: 'PATCH', headers: authenticatedHeaders(token, true), body: JSON.stringify({ status }),
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível atualizar a conta.'))
  return response.json()
}

export async function createStaffUser(token: string, request: CreateStaffUserRequest): Promise<AuthenticatedUser> {
  const response = await fetch('/api/admin/users', {
    method: 'POST', headers: authenticatedHeaders(token, true), body: JSON.stringify(request),
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível criar a conta interna.'))
  return response.json() as Promise<AuthenticatedUser>
}

export async function createEstablishment(token: string, request: CreateEstablishmentRequest): Promise<EstablishmentSummary> {
  const response = await fetch('/api/admin/establishments', {
    method: 'POST', headers: authenticatedHeaders(token, true), body: JSON.stringify(request),
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível adicionar o local.'))
  return response.json() as Promise<EstablishmentSummary>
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
