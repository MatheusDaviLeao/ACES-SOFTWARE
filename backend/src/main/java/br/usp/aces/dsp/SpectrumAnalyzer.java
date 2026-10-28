package br.usp.aces.dsp;

import java.util.ArrayList;
import java.util.List;

import org.jtransforms.fft.DoubleFFT_1D;

/**
 * Calcula FFT unilateral com remoção de DC, janela de Hann e normalização de ganho coerente.
 */
public final class SpectrumAnalyzer {

    public SpectrumAnalysis analyze(double[] samples, int sampleRateHz) {
        return analyze(samples, sampleRateHz, FrequencyBand.INITIAL_BANDS);
    }

    public SpectrumAnalysis analyze(double[] samples, int sampleRateHz, List<FrequencyBand> bands) {
        if (samples.length < 2 || sampleRateHz <= 0 || bands == null) {
            throw new IllegalArgumentException("FFT exige ao menos duas amostras, taxa positiva e bandas definidas.");
        }

        double mean = 0.0;
        for (double sample : samples) {
            if (!Double.isFinite(sample) || sample < -1.0 || sample > 1.0) {
                throw new IllegalArgumentException("As amostras devem ser finitas e normalizadas no intervalo [-1.0, 1.0].");
            }
            mean += sample;
        }
        mean /= samples.length;

        double[] complexSpectrum = new double[samples.length * 2];
        double windowSum = 0.0;
        double windowSumOfSquares = 0.0;
        for (int index = 0; index < samples.length; index++) {
            double hann = 0.5 * (1.0 - Math.cos(2.0 * Math.PI * index / (samples.length - 1)));
            windowSum += hann;
            windowSumOfSquares += hann * hann;
            complexSpectrum[index * 2] = (samples[index] - mean) * hann;
        }

        new DoubleFFT_1D(samples.length).complexForward(complexSpectrum);

        int oneSidedBinCount = samples.length / 2 + 1;
        double binWidthHz = sampleRateHz / (double) samples.length;
        double coherentGain = windowSum / samples.length;
        double[] frequenciesHz = new double[oneSidedBinCount];
        double[] magnitudes = new double[oneSidedBinCount];
        double[] powers = new double[oneSidedBinCount];

        int dominantBin = 1;
        for (int bin = 0; bin < oneSidedBinCount; bin++) {
            double real = complexSpectrum[bin * 2];
            double imaginary = complexSpectrum[bin * 2 + 1];
            boolean edgeBin = bin == 0 || (samples.length % 2 == 0 && bin == samples.length / 2);
            double scale = (edgeBin ? 1.0 : 2.0) / (samples.length * coherentGain);
            double magnitude = Math.hypot(real, imaginary) * scale;

            frequenciesHz[bin] = bin * binWidthHz;
            magnitudes[bin] = magnitude;
            double squaredFftMagnitude = real * real + imaginary * imaginary;
            powers[bin] = squaredFftMagnitude / (samples.length * windowSumOfSquares) * (edgeBin ? 1.0 : 2.0);
            if (bin > 0 && magnitude > magnitudes[dominantBin]) {
                dominantBin = bin;
            }
        }

        return new SpectrumAnalysis(
                samples.length,
                sampleRateHz,
                binWidthHz,
                frequenciesHz[dominantBin],
                frequenciesHz,
                magnitudes,
                aggregateBands(bands, frequenciesHz, powers, sampleRateHz / 2.0));
    }

    private List<FrequencyBandEnergy> aggregateBands(
            List<FrequencyBand> bands, double[] frequenciesHz, double[] powers, double nyquistHz) {
        List<FrequencyBandEnergy> energies = new ArrayList<>(bands.size());
        for (FrequencyBand band : bands) {
            double effectiveLowerHz = Math.min(band.lowerHz(), nyquistHz);
            double effectiveUpperHz = Math.min(band.upperHz(), nyquistHz);
            double power = 0.0;
            for (int bin = 0; bin < frequenciesHz.length; bin++) {
                if (frequenciesHz[bin] >= effectiveLowerHz && frequenciesHz[bin] < effectiveUpperHz) {
                    power += powers[bin];
                }
            }
            energies.add(new FrequencyBandEnergy(band.name(), effectiveLowerHz, effectiveUpperHz, power));
        }
        return List.copyOf(energies);
    }
}
