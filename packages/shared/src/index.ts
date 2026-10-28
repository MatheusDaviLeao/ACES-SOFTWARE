/** Contratos compartilháveis entre os clientes web e mobile. */
export interface HealthResponse {
  status: 'UP'
  service: 'aces-backend'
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
  quality: 'VALID' | 'SYNTHETIC' | 'MISSING' | 'STALE' | 'ERROR'
  calibrated: false
  synthetic: boolean
}

export interface SessionMeasurementsResponse {
  establishmentId: number
  deviceId: number
  sessionId: number
  status: 'ACTIVE' | 'COMPLETED' | 'FAILED'
  sampleRateHz: number
  measurements: MeasurementWindow[]
}
