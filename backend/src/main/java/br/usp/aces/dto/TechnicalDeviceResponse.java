package br.usp.aces.dto;

import java.time.Instant;

import br.usp.aces.model.DeviceStatus;

public record TechnicalDeviceResponse(
        long id,
        String displayName,
        String hardwareVersion,
        DeviceStatus status,
        Instant lastMeasurementAt) { }
