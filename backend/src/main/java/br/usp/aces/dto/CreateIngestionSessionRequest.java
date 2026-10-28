package br.usp.aces.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

/** Abre uma sessão para um dispositivo já cadastrado. */
public record CreateIngestionSessionRequest(@NotNull Long deviceId, Instant startedAt) {
}
