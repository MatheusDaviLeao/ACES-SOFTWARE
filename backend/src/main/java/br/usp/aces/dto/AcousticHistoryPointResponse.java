package br.usp.aces.dto;

import java.time.Instant;

/** Métricas agregadas por minuto para a visualização histórica. */
public record AcousticHistoryPointResponse(
        Instant startedAt,
        int windowCount,
        Double averageRmsDbfs,
        Double maxPeakDbfs,
        double averageLowBandPower,
        double averageMidBandPower,
        double averageHighBandPower,
        double averageVeryHighBandPower,
        int abruptEventCount) { }
