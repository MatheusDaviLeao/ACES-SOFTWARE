import type { AcousticHistory, AcousticOverview, AuthResponse, AuthenticatedUser, ContributionSummary, CreateDeviceRequest, CreateEstablishmentRequest, CreateStaffUserRequest, DemoSessionRequest, EstablishmentDetails, EstablishmentImage, EstablishmentSummary, HealthResponse, LoginRequest, ManagedDevice, ManagedUser, ModerationReview, OwnReview, PerceptualAnalysis, RegisterRequest, ReviewStatus, SessionMeasurementsResponse, SoundEvent, TechnicalDevice, TechnicalEstablishment, TechnicalSessionHistory, UpdateDeviceRequest, UpdateEstablishmentDescriptionRequest, UpdateManagedEstablishmentRequest, UpsertReviewRequest, UserStatus, VideoSoundImportResponse } from '@aces/shared'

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

export async function getSessionMeasurements(token: string, sessionId: number, windowMinutes?: number): Promise<SessionMeasurementsResponse> {
  const params = new URLSearchParams()
  if (windowMinutes) params.set('windowMinutes', String(windowMinutes))
  const suffix = params.size ? `?${params}` : ''
  const response = await fetch(`/api/internal/sessions/${sessionId}/measurements${suffix}`, { headers: authenticatedHeaders(token) })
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

export async function getContributionSummary(token: string): Promise<ContributionSummary> {
  const response = await fetch('/api/auth/contributions', { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error('Não foi possível carregar suas contribuições.')
  return response.json() as Promise<ContributionSummary>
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

export async function getOwnReview(token: string, establishmentId: number): Promise<OwnReview | null> {
  const response = await fetch(`/api/establishments/${establishmentId}/my-review`, { headers: authenticatedHeaders(token) })
  if (response.status === 204) return null
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível carregar sua avaliação.'))
  return response.json() as Promise<OwnReview>
}

export interface ModerationReviewFilters {
  establishmentId?: number
  rating?: number
  author?: string
  status?: 'PUBLISHED' | 'REMOVED'
}

export async function getReviewsForModeration(token: string, filters: ModerationReviewFilters = {}): Promise<ModerationReview[]> {
  const params = new URLSearchParams()
  if (filters.establishmentId) params.set('establishmentId', String(filters.establishmentId))
  if (filters.rating) params.set('rating', String(filters.rating))
  if (filters.author?.trim()) params.set('author', filters.author.trim())
  if (filters.status) params.set('status', filters.status)
  const suffix = params.size ? `?${params}` : ''
  const response = await fetch(`/api/moderation/reviews${suffix}`, { headers: authenticatedHeaders(token) })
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

export async function getManagedUsers(token: string, query?: string): Promise<ManagedUser[]> {
  const suffix = query?.trim() ? `?query=${encodeURIComponent(query.trim())}` : ''
  const response = await fetch(`/api/moderation/users${suffix}`, { headers: authenticatedHeaders(token) })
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

export async function updateEstablishmentDescription(token: string, establishmentId: number, request: UpdateEstablishmentDescriptionRequest): Promise<EstablishmentSummary> {
  const response = await fetch(`/api/admin/establishments/${establishmentId}`, {
    method: 'PATCH', headers: authenticatedHeaders(token, true), body: JSON.stringify(request),
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível salvar o resumo.'))
  return response.json() as Promise<EstablishmentSummary>
}

export async function deleteEstablishmentImage(token: string, establishmentId: number, imageId: number): Promise<void> {
  const response = await fetch(`/api/admin/establishments/${establishmentId}/images/${imageId}`, {
    method: 'DELETE', headers: authenticatedHeaders(token),
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível remover a imagem.'))
}

export async function uploadEstablishmentImage(token: string, establishmentId: number, image: File): Promise<EstablishmentImage> {
  const body = new FormData()
  body.append('image', image)
  const response = await fetch(`/api/admin/establishments/${establishmentId}/images`, {
    method: 'POST', headers: { Authorization: `Bearer ${token}` }, body,
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível enviar a imagem.'))
  return response.json() as Promise<EstablishmentImage>
}

export async function deleteEstablishment(token: string, establishmentId: number): Promise<void> {
  const response = await fetch(`/api/admin/establishments/${establishmentId}`, {
    method: 'DELETE', headers: authenticatedHeaders(token),
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível remover o local.'))
}

export async function importSimulatedVideo(token: string, video: File): Promise<VideoSoundImportResponse> {
  const body = new FormData()
  body.append('video', video)
  const response = await fetch('/api/admin/simulated-video', {
    method: 'POST', headers: { Authorization: `Bearer ${token}` }, body,
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível iniciar a análise do vídeo.'))
  return response.json() as Promise<VideoSoundImportResponse>
}

export async function getSimulatedVideoEvents(token: string): Promise<SoundEvent[]> {
  const response = await fetch('/api/admin/simulated-video/events', { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível carregar os eventos sonoros.'))
  return response.json() as Promise<SoundEvent[]>
}

export async function getSessionSoundEvents(token: string, sessionId: number): Promise<SoundEvent[]> {
  const response = await fetch(`/api/admin/establishments/sessions/${sessionId}/sound-events`, { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível carregar os eventos identificados.'))
  return response.json() as Promise<SoundEvent[]>
}

export async function getSoundClassifierStatus(token: string): Promise<{ yamnet: boolean, efficientAt: boolean }> {
  const response = await fetch('/api/admin/establishments/sound-classifiers', { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível verificar os modelos.'))
  return response.json() as Promise<{ yamnet: boolean, efficientAt: boolean }>
}

export async function getPeriodSoundEvents(token: string, establishmentId: number, from: string, to: string): Promise<SoundEvent[]> {
  const params = new URLSearchParams({ from, to })
  const response = await fetch(`/api/admin/establishments/${establishmentId}/sound-events?${params}`, { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível carregar os eventos do período.'))
  return response.json() as Promise<SoundEvent[]>
}

export async function getManagedEstablishment(token: string): Promise<EstablishmentDetails> {
  const response = await fetch('/api/manager/establishment', { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível carregar o local gerenciado.'))
  return response.json() as Promise<EstablishmentDetails>
}

export async function updateManagedEstablishment(token: string, request: UpdateManagedEstablishmentRequest): Promise<EstablishmentDetails> {
  const response = await fetch('/api/manager/establishment', {
    method: 'PATCH', headers: authenticatedHeaders(token, true), body: JSON.stringify(request),
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível salvar a descrição.'))
  return response.json() as Promise<EstablishmentDetails>
}

export async function uploadManagedEstablishmentImage(token: string, image: File): Promise<EstablishmentImage> {
  const body = new FormData()
  body.append('image', image)
  const response = await fetch('/api/manager/establishment/images', {
    method: 'POST', headers: { Authorization: `Bearer ${token}` }, body,
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível enviar a imagem.'))
  return response.json() as Promise<EstablishmentImage>
}

export async function deleteManagedEstablishmentImage(token: string, imageId: number): Promise<void> {
  const response = await fetch(`/api/manager/establishment/images/${imageId}`, {
    method: 'DELETE', headers: authenticatedHeaders(token),
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível remover a imagem.'))
}

export function establishmentImageUrl(establishmentId: number, imageId: number) {
  return `/api/establishments/${establishmentId}/images/${imageId}`
}

export async function getManagedDevices(token: string, establishmentId: number): Promise<ManagedDevice[]> {
  const response = await fetch(`/api/admin/devices?establishmentId=${establishmentId}`, { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível carregar os dispositivos.'))
  return response.json() as Promise<ManagedDevice[]>
}

export async function createDevice(token: string, request: CreateDeviceRequest): Promise<ManagedDevice> {
  const response = await fetch('/api/admin/devices', {
    method: 'POST', headers: authenticatedHeaders(token, true), body: JSON.stringify(request),
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível cadastrar o dispositivo.'))
  return response.json() as Promise<ManagedDevice>
}

export async function updateDevice(token: string, deviceId: number, request: UpdateDeviceRequest): Promise<ManagedDevice> {
  const response = await fetch(`/api/admin/devices/${deviceId}`, {
    method: 'PATCH', headers: authenticatedHeaders(token, true), body: JSON.stringify(request),
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível atualizar o dispositivo.'))
  return response.json() as Promise<ManagedDevice>
}

export async function deleteDevice(token: string, deviceId: number): Promise<void> {
  const response = await fetch(`/api/admin/devices/${deviceId}`, {
    method: 'DELETE', headers: authenticatedHeaders(token),
  })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível remover o dispositivo.'))
}

export async function getTechnicalEstablishments(token: string): Promise<TechnicalEstablishment[]> {
  const response = await fetch('/api/internal/establishments', { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível carregar os locais monitorados.'))
  return response.json() as Promise<TechnicalEstablishment[]>
}

export async function getTechnicalDevices(token: string, establishmentId: number): Promise<TechnicalDevice[]> {
  const response = await fetch(`/api/internal/establishments/${establishmentId}/devices`, { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível carregar os dispositivos.'))
  return response.json() as Promise<TechnicalDevice[]>
}

export interface SessionHistoryFilters {
  deviceId?: number
  from?: string
  to?: string
  status?: 'ACTIVE' | 'COMPLETED' | 'FAILED'
  page?: number
  size?: number
}

export async function getTechnicalSessionHistory(token: string, establishmentId: number, filters: SessionHistoryFilters): Promise<TechnicalSessionHistory> {
  const params = new URLSearchParams()
  if (filters.deviceId) params.set('deviceId', String(filters.deviceId))
  if (filters.from) params.set('from', filters.from)
  if (filters.to) params.set('to', filters.to)
  if (filters.status) params.set('status', filters.status)
  params.set('page', String(filters.page ?? 0))
  params.set('size', String(filters.size ?? 20))
  const response = await fetch(`/api/internal/establishments/${establishmentId}/sessions?${params}`, { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível carregar o histórico de sessões.'))
  return response.json() as Promise<TechnicalSessionHistory>
}

export async function getAcousticHistory(token: string, establishmentId: number, from: string, to: string): Promise<AcousticHistory> {
  const params = new URLSearchParams({ from, to })
  const response = await fetch(`/api/internal/establishments/${establishmentId}/acoustic-history?${params}`, { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível carregar o histórico acústico.'))
  return response.json() as Promise<AcousticHistory>
}

export async function getAcousticOverview(token: string, establishmentId: number, from: string, to: string): Promise<AcousticOverview> {
  const params = new URLSearchParams({ from, to })
  const response = await fetch(`/api/internal/establishments/${establishmentId}/acoustic-overview?${params}`, { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível carregar a visão geral acústica.'))
  return response.json() as Promise<AcousticOverview>
}

export async function getSimulatedVideoOverview(token: string, from: string, to: string): Promise<AcousticOverview> {
  const params = new URLSearchParams({ from, to })
  const response = await fetch(`/api/admin/simulated-video/overview?${params}`, { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível carregar a visão geral da simulação.'))
  return response.json() as Promise<AcousticOverview>
}

export interface PerceptualAnalysisFilters {
  from?: string
  to?: string
}

export async function getPerceptualAnalysis(token: string, establishmentId: number, filters: PerceptualAnalysisFilters): Promise<PerceptualAnalysis> {
  const params = new URLSearchParams()
  if (filters.from) params.set('from', filters.from)
  if (filters.to) params.set('to', filters.to)
  const suffix = params.size ? `?${params}` : ''
  const response = await fetch(`/api/internal/establishments/${establishmentId}/perceptual-analysis${suffix}`, { headers: authenticatedHeaders(token) })
  if (!response.ok) throw new Error(await readProblem(response, 'Não foi possível carregar a análise perceptiva.'))
  return response.json() as Promise<PerceptualAnalysis>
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
