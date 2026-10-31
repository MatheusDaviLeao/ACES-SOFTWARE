ALTER TABLE devices ADD COLUMN display_name VARCHAR(100);
ALTER TABLE devices ADD COLUMN last_measurement_at TIMESTAMP WITH TIME ZONE;

UPDATE devices
SET display_name = 'Dispositivo ' || id
WHERE display_name IS NULL;

ALTER TABLE devices ALTER COLUMN display_name SET NOT NULL;
