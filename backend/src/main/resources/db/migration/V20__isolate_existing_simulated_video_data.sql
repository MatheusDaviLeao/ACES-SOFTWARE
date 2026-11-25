-- Cria o ambiente técnico antes de migrar os testes realizados nas versões anteriores.
INSERT INTO establishments (name, description, address, category, simulation_environment, created_at, updated_at)
SELECT '[interno] Simulação de vídeo ACES', 'Ambiente interno para processamento de vídeos simulados.', NULL, NULL, TRUE, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM establishments WHERE simulation_environment = TRUE);

-- Eventos de vídeo nunca representam ocorrências de um local real.
UPDATE sound_events
SET establishment_id = (SELECT id FROM establishments WHERE simulation_environment = TRUE LIMIT 1)
WHERE source = 'VIDEO_IMPORT'
  AND establishment_id <> (SELECT id FROM establishments WHERE simulation_environment = TRUE LIMIT 1);

-- As sessões DSP anteriores usam o dispositivo virtual. Renomeá-lo evita colisão
-- da restrição de nome ao reuni-los no ambiente interno.
UPDATE devices
SET display_name = 'Vídeo simulado #' || id
WHERE hardware_version = 'Vídeo simulado'
  AND establishment_id <> (SELECT id FROM establishments WHERE simulation_environment = TRUE LIMIT 1);

UPDATE devices
SET establishment_id = (SELECT id FROM establishments WHERE simulation_environment = TRUE LIMIT 1)
WHERE hardware_version = 'Vídeo simulado'
  AND establishment_id <> (SELECT id FROM establishments WHERE simulation_environment = TRUE LIMIT 1);
