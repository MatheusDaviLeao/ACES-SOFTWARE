package br.usp.aces.dsp;

/** Calcula métricas independentes de controller, banco ou transporte de rede. */
public final class AcousticProcessingService {

    public AcousticMetrics analyze(double[] samples, int sampleRateHz) {
        if (samples.length == 0 || sampleRateHz <= 0) {
            throw new IllegalArgumentException("Uma janela com amostras e taxa de amostragem válidas é obrigatória.");
        }

        double sumOfSquares = 0.0;
        double peak = 0.0;
        for (double sample : samples) {
            if (!Double.isFinite(sample) || sample < -1.0 || sample > 1.0) {
                throw new IllegalArgumentException("As amostras devem ser finitas e normalizadas no intervalo [-1.0, 1.0].");
            }
            double absoluteSample = Math.abs(sample);
            sumOfSquares += sample * sample;
            peak = Math.max(peak, absoluteSample);
        }

        double rms = Math.sqrt(sumOfSquares / samples.length);
        return new AcousticMetrics(
                sampleRateHz,
                samples.length,
                samples.length * 1_000.0 / sampleRateHz,
                rms,
                toDbfsOrNull(rms),
                peak,
                toDbfsOrNull(peak));
    }

    private Double toDbfsOrNull(double amplitude) {
        return amplitude == 0.0 ? null : 20.0 * Math.log10(amplitude);
    }
}
