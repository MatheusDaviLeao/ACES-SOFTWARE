ALTER TABLE devices DROP CONSTRAINT devices_device_code_format_check;

ALTER TABLE devices
    ALTER COLUMN device_code TYPE VARCHAR(8);

UPDATE devices
SET device_code = UPPER(LPAD(TO_HEX(device_code::INTEGER), 8, '0'));

ALTER TABLE devices
    ADD CONSTRAINT devices_device_code_format_check CHECK (device_code ~ '^[0-9A-F]{8}$');
