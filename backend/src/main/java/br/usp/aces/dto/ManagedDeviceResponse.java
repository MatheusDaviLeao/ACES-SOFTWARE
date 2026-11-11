package br.usp.aces.dto;

import java.time.Instant;

import br.usp.aces.model.DeviceStatus;

public record ManagedDeviceResponse(
        long id,
        long establishmentId,
        String establishmentName,
        String displayName,
        String deviceCode,
        String hardwareVersion,
        DeviceStatus status,
        Instant lastMeasurementAt) { }
