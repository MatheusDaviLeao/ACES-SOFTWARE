package br.usp.aces.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Parâmetros opcionais do simulador. Todos os campos nulos usam os valores de demonstração. */
public record DemoSessionRequest(
        @DecimalMin("20.0") @DecimalMax("20000.0") Double baseFrequencyHz,
        @DecimalMin("0.01") @DecimalMax("0.95") Double amplitude,
        @Min(100) @Max(60000) Integer durationMs,
        @Min(50) @Max(1000) Integer windowDurationMs,
        @DecimalMin("0.0") @DecimalMax("5000.0") Double frequencyVariationHz,
        @DecimalMin("0.0") @DecimalMax("0.8") Double amplitudeVariation,
        @Min(0) @Max(1000) Integer abruptEventEveryWindows,
        @DecimalMin("20.0") @DecimalMax("20000.0") Double tonalFrequencyHz,
        @DecimalMin("0.0") @DecimalMax("0.5") Double tonalAmplitude) {
}
