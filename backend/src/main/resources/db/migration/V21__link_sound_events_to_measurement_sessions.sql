ALTER TABLE sound_events ADD COLUMN IF NOT EXISTS measurement_session_id BIGINT;
CREATE INDEX IF NOT EXISTS idx_sound_events_session_started_at
    ON sound_events (measurement_session_id, started_at DESC);
