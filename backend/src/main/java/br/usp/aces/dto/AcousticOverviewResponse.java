package br.usp.aces.dto;

import java.time.Instant;
import java.util.List;

/** Agregados leves para a visão geral do Painel técnico, sem enviar todas as janelas ao navegador. */
public record AcousticOverviewResponse(
        Instant periodStart, Instant periodEnd, double coveredSeconds, Double coverageRatio,
        Instant lastMeasurementAt, boolean classifierAvailable, List<SoundCategoryResponse> soundCategories,
        List<AcousticTimelinePointResponse> timeline, List<SoundEventMarkerResponse> eventMarkers) {
    public record SoundCategoryResponse(String name, double detectedSeconds, int episodes) { }
    public record AcousticTimelinePointResponse(Instant startedAt, Double rmsDbfs, Double peakDbfs,
            double coveredSeconds) { }
    public record SoundEventMarkerResponse(Instant startedAt, Instant endedAt, String name, String source) { }
}
