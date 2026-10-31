ALTER TABLE devices
ADD CONSTRAINT devices_establishment_display_name_unique UNIQUE (establishment_id, display_name);
