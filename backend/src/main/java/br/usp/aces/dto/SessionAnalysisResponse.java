package br.usp.aces.dto;

import java.util.List;

/** Indicadores derivados da série temporal de uma sessão. */
public record SessionAnalysisResponse(
        Double intensityVariationDb,
        int abruptEventCount,
        List<TonalComponentResponse> persistentTonalComponents,
        TonalComponentResponse dominantPersistentTonalComponent,
        List<ActivityPeriodResponse> activityPeriods) {
}
