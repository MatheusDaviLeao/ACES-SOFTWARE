package br.usp.aces.dto;

import java.time.Instant;

/** Componente tonal experimental identificado em janelas consecutivas. */
public record TonalComponentResponse(
        double frequencyHz,
        Instant startedAt,
        Instant endedAt,
        int windowCount,
        double energyScore) {
}
