package br.usp.aces.dsp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class AcousticProcessingServiceTest {

    private final AcousticProcessingService processingService = new AcousticProcessingService();
    private final SineWaveGenerator sineWaveGenerator = new SineWaveGenerator();

    @Test
    void calculatesExpectedMetricsForOneKilohertzSineWave() {
        double[] samples = sineWaveGenerator.generate(1_000.0, 0.5, 48_000, 4_800);

        AcousticMetrics metrics = processingService.analyze(samples, 48_000);

        assertThat(metrics.sampleCount()).isEqualTo(4_800);
        assertThat(metrics.durationMs()).isCloseTo(100.0, within(0.000_001));
        assertThat(metrics.rms()).isCloseTo(0.353_553, within(0.000_001));
        assertThat(metrics.rmsDbfs()).isCloseTo(-9.030_9, within(0.000_1));
        assertThat(metrics.peak()).isCloseTo(0.5, within(0.000_001));
        assertThat(metrics.peakDbfs()).isCloseTo(-6.020_6, within(0.000_1));
    }

    @Test
    void representsDigitalSilenceWithoutFalselyCallingItZeroDbfs() {
        AcousticMetrics metrics = processingService.analyze(new double[] {0.0, 0.0, 0.0}, 48_000);

        assertThat(metrics.rms()).isZero();
        assertThat(metrics.peak()).isZero();
        assertThat(metrics.rmsDbfs()).isNull();
        assertThat(metrics.peakDbfs()).isNull();
    }
}
