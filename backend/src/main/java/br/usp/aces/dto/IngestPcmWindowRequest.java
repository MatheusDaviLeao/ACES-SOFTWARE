package br.usp.aces.dto;

import java.time.Instant;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Janela PCM mono, signed 16-bit little-endian, codificada em Base64 para o transporte HTTP inicial. */
public record IngestPcmWindowRequest(
        @Min(1) long sequence,
        @NotNull Instant capturedAt,
        @NotBlank String pcmBase64) {
}
