package br.usp.aces.dto;

import java.time.Instant;

import br.usp.aces.model.MeasurementQuality;
import br.usp.aces.model.MeasurementSessionStatus;

public record TechnicalSessionSummaryResponse(
        long id,
        long deviceId,
        String deviceDisplayName,
        Instant startedAt,
        Instant endedAt,
        MeasurementSessionStatus status,
        int sampleRateHz,
        int bitsPerSample,
        int channels,
        long windowCount,
        Instant lastWindowAt,
        MeasurementQuality lastQuality,
        Boolean synthetic) { }
