package br.usp.aces.dsp;

/** Resultado das métricas de uma janela de áudio digital normalizado. */
public record AcousticMetrics(
        int sampleRateHz,
        int sampleCount,
        double durationMs,
        double rms,
        Double rmsDbfs,
        double peak,
        Double peakDbfs) {
}
