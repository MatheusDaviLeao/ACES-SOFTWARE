package br.usp.aces.dto;

import java.time.Instant;
import java.util.List;

import br.usp.aces.model.MeasurementQuality;

public record MeasurementWindowResponse(
        long sequence,
        Instant capturedAt,
        double durationMs,
        int sampleCount,
        double rms,
        Double rmsDbfs,
        double peak,
        Double peakDbfs,
        List<FrequencyBandEnergyResponse> bands,
        double dominantFrequencyHz,
        boolean abruptEvent,
        List<Double> tonalPeakFrequenciesHz,
        MeasurementQuality quality,
        boolean calibrated,
        boolean synthetic) {
}
