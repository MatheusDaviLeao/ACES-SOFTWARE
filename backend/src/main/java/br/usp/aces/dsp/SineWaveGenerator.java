package br.usp.aces.dsp;

/** Fonte determinística para fixtures e testes de DSP; não representa uma medição real. */
public final class SineWaveGenerator {

    public double[] generate(double frequencyHz, double amplitude, int sampleRateHz, int sampleCount) {
        if (frequencyHz <= 0.0 || frequencyHz >= sampleRateHz / 2.0) {
            throw new IllegalArgumentException("A frequência deve estar entre 0 e a frequência de Nyquist.");
        }
        if (amplitude <= 0.0 || amplitude > 1.0 || sampleRateHz <= 0 || sampleCount <= 0) {
            throw new IllegalArgumentException("Amplitude, taxa de amostragem e quantidade de amostras devem ser válidas.");
        }

        double[] samples = new double[sampleCount];
        for (int index = 0; index < sampleCount; index++) {
            samples[index] = amplitude * Math.sin(2.0 * Math.PI * frequencyHz * index / sampleRateHz);
        }
        return samples;
    }
}
