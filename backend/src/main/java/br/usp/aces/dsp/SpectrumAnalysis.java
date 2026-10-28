package br.usp.aces.dsp;

import java.util.List;

/** Espectro unilateral normalizado e seu resumo por bandas. */
public record SpectrumAnalysis(
        int fftSize,
        int sampleRateHz,
        double binWidthHz,
        double dominantFrequencyHz,
        double[] frequenciesHz,
        double[] magnitudes,
        List<FrequencyBandEnergy> bands) {
}
