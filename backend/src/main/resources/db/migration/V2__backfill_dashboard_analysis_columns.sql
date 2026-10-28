-- Compatibilidade com bancos criados antes dos indicadores do dashboard.
ALTER TABLE acoustic_windows ADD COLUMN IF NOT EXISTS dominant_frequency_hz DOUBLE PRECISION NOT NULL DEFAULT 0;
ALTER TABLE acoustic_windows ADD COLUMN IF NOT EXISTS abrupt_event BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE acoustic_windows ADD COLUMN IF NOT EXISTS tonal_peak_frequencies_hz VARCHAR(500) NOT NULL DEFAULT '';
