/** Contratos compartilháveis entre os clientes web e mobile. */
export interface HealthResponse {
  status: 'UP'
  service: 'aces-backend'
}

export type UserRole = 'USER' | 'MODERATOR' | 'ANALYST' | 'ADMIN'

export interface AuthenticatedUser {
  id: number
  email: string
  displayName: string
  role: UserRole
}

export interface AuthResponse {
  accessToken: string
  expiresAt: string
  user: AuthenticatedUser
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
  activityPeriods: ActivityPeriod[]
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
