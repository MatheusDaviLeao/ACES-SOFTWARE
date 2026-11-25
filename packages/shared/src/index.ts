/** Contratos compartilháveis entre os clientes web e mobile. */
export interface HealthResponse {
  status: 'UP'
  service: 'aces-backend'
}

export type UserRole = 'USER' | 'ESTABLISHMENT_MANAGER' | 'MODERATOR' | 'ANALYST' | 'ADMIN'

export interface AuthenticatedUser {
  id: number
  email: string
  displayName: string
  role: UserRole
  establishmentId: number | null
}

export interface AuthResponse {
  accessToken: string
  expiresAt: string
  user: AuthenticatedUser
}

export interface ContributionSummary {
  publishedReviewCount: number
}

export interface SoundEvent {
  id: number
  description: string
  displayGroup: string
  className: string
  startedAt: string
  endedAt: string
  durationSeconds: number
  maxScore: number
  source: string
  modelVersion: string
}

export interface VideoSoundImportResponse {
  status: 'PROCESSING'
  message: string
  sessionId: number
}

export interface SoundCategory { name: string, detectedSeconds: number, episodes: number }
export interface AcousticTimelinePoint { startedAt: string, rmsDbfs: number | null, peakDbfs: number | null, coveredSeconds: number }
export interface SoundEventMarker { startedAt: string, endedAt: string, name: string, source: 'YAMNet' | 'EfficientAT' | 'DSP' }
export interface AcousticOverview {
  periodStart: string
  periodEnd: string
  coveredSeconds: number
  coverageRatio: number | null
  lastMeasurementAt: string | null
  classifierAvailable: boolean
  soundCategories: SoundCategory[]
  timeline: AcousticTimelinePoint[]
  eventMarkers: SoundEventMarker[]
}

export interface RegisterRequest {
  email: string
  displayName: string
  password: string
}

export interface LoginRequest {
  email: string
  password: string
}

export type ReviewStatus = 'PUBLISHED' | 'HIDDEN' | 'REMOVED'

export interface PlaceReview {
  id: number
  rating: number
  comment: string | null
  authorDisplayName: string
  createdAt: string
  updatedAt: string
  status: ReviewStatus
}

export interface EstablishmentSummary {
  id: number
  name: string
  description: string | null
  address: string | null
  category: string | null
  averageRating: number | null
  reviewCount: number
  images: EstablishmentImage[]
}

export interface EstablishmentImage {
  id: number
}

export interface EstablishmentDetails extends EstablishmentSummary {
  perceptualSummary: PerceptualSummary
  reviews: PlaceReview[]
}

export type PerceptualRating = 1 | 2 | 3 | 4 | 5

export interface PerceptualAssessmentInput {
  intensityComfortRating: PerceptualRating
  soundPredictabilityRating: PerceptualRating
  repetitiveSoundComfortRating: PerceptualRating
  conversationEaseRating: PerceptualRating
  visitDate?: string
  researchConsent: boolean
}

export interface PerceptualAssessment extends PerceptualAssessmentInput {
  questionnaireVersion: string
}

export interface PerceptualDimensionSummary {
  averageRating: number
}

export interface PerceptualSummary {
  available: boolean
  responseCount: number
  intensityComfort: PerceptualDimensionSummary | null
  soundPredictability: PerceptualDimensionSummary | null
  repetitiveSoundComfort: PerceptualDimensionSummary | null
  conversationEase: PerceptualDimensionSummary | null
}

export interface OwnReview {
  rating: number
  comment: string | null
  perception: PerceptualAssessment | null
}

export interface UpsertReviewRequest {
  rating: number
  comment?: string
  perception?: PerceptualAssessmentInput
  removePerception?: boolean
}

export interface PerceptualAnalysis {
  from: string | null
  to: string | null
  consentedResponses: PerceptualSummary
  objectiveSessionCount: number
}

export interface ModerationReview {
  id: number
  establishmentId: number
  establishmentName: string
  authorId: number
  authorDisplayName: string
  authorEmail: string
  rating: number
  comment: string | null
  status: ReviewStatus
  createdAt: string
  updatedAt: string
}

export type UserStatus = 'ACTIVE' | 'SUSPENDED'

export interface ManagedUser extends AuthenticatedUser {
  status: UserStatus
  createdAt: string
}

export interface CreateStaffUserRequest {
  email: string
  displayName: string
  password: string
  role: Exclude<UserRole, 'USER'>
  establishmentId?: number
}

export interface UpdateManagedEstablishmentRequest {
  description: string
}

export interface UpdateEstablishmentDescriptionRequest {
  description: string
}

export interface CreateEstablishmentRequest {
  name: string
  description?: string
  address?: string
  category?: string
}

export interface CreateDeviceRequest {
  establishmentId: number
  displayName: string
  hardwareVersion: string
  status: DeviceStatus
}

export interface UpdateDeviceRequest extends CreateDeviceRequest {}

export interface ManagedDevice extends CreateDeviceRequest {
  id: number
  establishmentName: string
  deviceCode: string
  lastMeasurementAt: string | null
}

export type DeviceStatus = 'ACTIVE' | 'INACTIVE' | 'ERROR'
export type MeasurementSessionStatus = 'ACTIVE' | 'COMPLETED' | 'FAILED'
export type MeasurementQuality = 'VALID' | 'SYNTHETIC' | 'MISSING' | 'STALE' | 'ERROR'

export interface TechnicalEstablishment {
  id: number
  name: string
  address: string | null
  category: string | null
  deviceCount: number
  lastMeasurementAt: string | null
}

export interface TechnicalDevice {
  id: number
  displayName: string
  hardwareVersion: string
  status: DeviceStatus
  lastMeasurementAt: string | null
}

export interface TechnicalSessionSummary {
  id: number
  deviceId: number
  deviceDisplayName: string
  startedAt: string
  endedAt: string | null
  status: MeasurementSessionStatus
  sampleRateHz: number
  bitsPerSample: number
  channels: number
  windowCount: number
  lastWindowAt: string | null
  lastQuality: MeasurementQuality | null
  synthetic: boolean | null
}

export interface TechnicalSessionHistory {
  content: TechnicalSessionSummary[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

/** Formato de aquisição confirmado para o primeiro hardware integrado. */
export interface PcmAcquisitionFormat {
  encoding: 'PCM_SIGNED'
  bitsPerSample: 16
  byteOrder: 'LITTLE_ENDIAN'
  channels: 1
  sampleRateHz: 48_000
}

export const PCM_ACQUISITION_FORMAT: PcmAcquisitionFormat = {
  encoding: 'PCM_SIGNED',
  bitsPerSample: 16,
  byteOrder: 'LITTLE_ENDIAN',
  channels: 1,
  sampleRateHz: 48_000,
}

/** Métricas de uma janela de PCM já processada pelo backend. */
export interface AcousticMetrics {
  sampleRateHz: number
  sampleCount: number
  durationMs: number
  rms: number
  rmsDbfs: number | null
  peak: number
  peakDbfs: number | null
  calibrated: false
  synthetic: boolean
}

export interface FrequencyBandEnergy {
  name: string
  lowerHz: number
  upperHz: number
  power: number
}

export interface SpectrumSummary {
  fftSize: number
  binWidthHz: number
  dominantFrequencyHz: number
  bands: FrequencyBandEnergy[]
}

export interface MeasurementWindow {
  sequence: number
  capturedAt: string
  durationMs: number
  sampleCount: number
  rms: number
  rmsDbfs: number | null
  peak: number
  peakDbfs: number | null
  bands: FrequencyBandEnergy[]
  dominantFrequencyHz: number
  abruptEvent: boolean
  tonalPeakFrequenciesHz: number[]
  quality: 'VALID' | 'SYNTHETIC' | 'MISSING' | 'STALE' | 'ERROR'
  calibrated: false
  synthetic: boolean
}

export interface TonalComponent {
  frequencyHz: number
  startedAt: string
  endedAt: string
  windowCount: number
  energyScore: number
}

export interface ActivityPeriod {
  startedAt: string
  endedAt: string
  averageRmsDbfs: number | null
  abruptEventCount: number
}

/** Indicadores experimentais calculados no backend a partir das janelas PCM da sessão. */
export interface SessionAnalysis {
  intensityVariationDb: number | null
  abruptEventCount: number
  persistentTonalComponents: TonalComponent[]
  dominantPersistentTonalComponent: TonalComponent | null
  activityPeriods: ActivityPeriod[]
}

export interface AcousticHistoryPoint {
  startedAt: string
  windowCount: number
  averageRmsDbfs: number | null
  maxPeakDbfs: number | null
  averageLowBandPower: number
  averageMidBandPower: number
  averageHighBandPower: number
  averageVeryHighBandPower: number
  abruptEventCount: number
}

export interface AcousticHistory {
  from: string
  to: string
  points: AcousticHistoryPoint[]
}

/** Configuração opcional, disponível somente para a rota de demonstração do perfil dev. */
export interface DemoSessionRequest {
  baseFrequencyHz?: number
  amplitude?: number
  durationMs?: number
  windowDurationMs?: number
  frequencyVariationHz?: number
  amplitudeVariation?: number
  abruptEventEveryWindows?: number
  tonalFrequencyHz?: number
  tonalAmplitude?: number
}

export interface SessionMeasurementsResponse {
  establishmentId: number
  deviceId: number
  sessionId: number
  status: 'ACTIVE' | 'COMPLETED' | 'FAILED'
  sampleRateHz: number
  measurements: MeasurementWindow[]
  analysis: SessionAnalysis
}
