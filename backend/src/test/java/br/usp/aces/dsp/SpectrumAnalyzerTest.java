package br.usp.aces.dsp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class SpectrumAnalyzerTest {

    private final SpectrumAnalyzer spectrumAnalyzer = new SpectrumAnalyzer();
    private final SineWaveGenerator sineWaveGenerator = new SineWaveGenerator();

    @Test
    void concentratesOneKilohertzSineWaveNearItsExpectedBinAndBand() {
        double[] samples = sineWaveGenerator.generate(1_000.0, 0.5, 48_000, 4_800);

        SpectrumAnalysis spectrum = spectrumAnalyzer.analyze(samples, 48_000);

        assertThat(spectrum.binWidthHz()).isCloseTo(10.0, within(0.000_001));
        assertThat(spectrum.dominantFrequencyHz()).isCloseTo(1_000.0, within(10.0));
        assertThat(spectrum.magnitudes()[100]).isCloseTo(0.5, within(0.001));
        assertThat(spectrum.bands().get(1).name()).isEqualTo("mid");
        assertThat(spectrum.bands().get(1).power()).isCloseTo(0.125, within(0.001));
    }

    @Test
    void removesDcOffsetBeforeComputingSpectrum() {
        double[] samples = new double[2_048];
        for (int index = 0; index < samples.length; index++) {
            samples[index] = 0.25;
        }

        SpectrumAnalysis spectrum = spectrumAnalyzer.analyze(samples, 48_000);

        assertThat(spectrum.magnitudes()[0]).isCloseTo(0.0, within(0.000_000_001));
        assertThat(spectrum.bands()).allSatisfy(band -> assertThat(band.power()).isZero());
    }

    @Test
    void scalesPowerWithAmplitudeAndMovesItToTheFrequencyBand() {
        SpectrumAnalysis quietMid = spectrumAnalyzer.analyze(sineWaveGenerator.generate(1_000.0, 0.25, 48_000, 4_800), 48_000);
        SpectrumAnalysis loudMid = spectrumAnalyzer.analyze(sineWaveGenerator.generate(1_000.0, 0.5, 48_000, 4_800), 48_000);
        SpectrumAnalysis high = spectrumAnalyzer.analyze(sineWaveGenerator.generate(4_000.0, 0.5, 48_000, 4_800), 48_000);

        assertThat(quietMid.bands().get(1).power()).isCloseTo(0.03125, within(0.001));
        assertThat(loudMid.bands().get(1).power()).isCloseTo(0.125, within(0.001));
        assertThat(high.bands().get(2).power()).isCloseTo(0.125, within(0.001));
        assertThat(high.bands().get(1).power()).isCloseTo(0.0, within(0.000_001));
    }
}
