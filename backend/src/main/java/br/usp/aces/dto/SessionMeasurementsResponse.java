package br.usp.aces.dto;

import java.util.List;

import br.usp.aces.model.MeasurementSessionStatus;

public record SessionMeasurementsResponse(
        Long establishmentId,
        Long deviceId,
        Long sessionId,
        MeasurementSessionStatus status,
        int sampleRateHz,
        List<MeasurementWindowResponse> measurements,
        SessionAnalysisResponse analysis) {
}
