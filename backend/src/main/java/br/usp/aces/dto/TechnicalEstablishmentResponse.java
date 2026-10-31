package br.usp.aces.dto;

import java.time.Instant;

public record TechnicalEstablishmentResponse(
        long id,
        String name,
        String address,
        String category,
        int deviceCount,
        Instant lastMeasurementAt) { }
