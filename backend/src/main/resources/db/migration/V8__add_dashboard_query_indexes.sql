-- Histórico técnico: as consultas sempre partem do dispositivo/local e ordenam por início.
CREATE INDEX measurement_sessions_device_started_at_idx
    ON measurement_sessions (device_id, started_at DESC);

-- Última janela, contagem e leitura cronológica das janelas de uma sessão.
CREATE INDEX acoustic_windows_session_captured_at_idx
    ON acoustic_windows (session_id, captured_at DESC);
