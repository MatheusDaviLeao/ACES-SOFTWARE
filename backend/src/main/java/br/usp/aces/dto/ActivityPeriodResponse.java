package br.usp.aces.dto;

import java.time.Instant;

/** Resumo de atividade acústica agrupado por minuto. */
public record ActivityPeriodResponse(
        Instant startedAt,
        Instant endedAt,
        Double averageRmsDbfs,
        int abruptEventCount) {
}
