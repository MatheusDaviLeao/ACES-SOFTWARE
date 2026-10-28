package br.usp.aces.dsp;

import java.util.List;

/** Faixa de frequência usada para agregar a potência do espectro. */
public record FrequencyBand(String name, double lowerHz, double upperHz) {

    public static final List<FrequencyBand> INITIAL_BANDS = List.of(
            new FrequencyBand("low", 20.0, 250.0),
            new FrequencyBand("mid", 250.0, 2_000.0),
            new FrequencyBand("high", 2_000.0, 8_000.0),
            new FrequencyBand("very-high", 8_000.0, 20_000.0));

    public FrequencyBand {
        if (name.isBlank() || lowerHz < 0.0 || upperHz <= lowerHz) {
            throw new IllegalArgumentException("Uma banda precisa de nome e limites de frequência válidos.");
        }
    }
}
