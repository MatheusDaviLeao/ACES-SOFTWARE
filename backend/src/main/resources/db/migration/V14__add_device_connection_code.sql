ALTER TABLE devices ADD COLUMN device_code CHAR(4);

WITH numbered_devices AS (
    SELECT id, LPAD((ROW_NUMBER() OVER (ORDER BY id))::TEXT, 4, '0') AS device_code
    FROM devices
)
UPDATE devices
SET device_code = numbered_devices.device_code
FROM numbered_devices
WHERE devices.id = numbered_devices.id;

ALTER TABLE devices ALTER COLUMN device_code SET NOT NULL;
ALTER TABLE devices ADD CONSTRAINT devices_device_code_unique UNIQUE (device_code);
ALTER TABLE devices ADD CONSTRAINT devices_device_code_format_check CHECK (device_code ~ '^[0-9]{4}$');
