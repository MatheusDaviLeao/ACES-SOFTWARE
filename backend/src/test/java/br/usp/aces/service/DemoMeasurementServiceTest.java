package br.usp.aces.service;

import static org.assertj.core.api.Assertions.assertThat;

import br.usp.aces.dto.SessionMeasurementsResponse;
import br.usp.aces.dto.DemoSessionRequest;
import br.usp.aces.repository.AcousticWindowRepository;
import br.usp.aces.repository.MeasurementSessionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DemoMeasurementServiceTest {

    @Autowired
    private DemoMeasurementService demoMeasurementService;

    @Autowired
    private MeasurementSessionRepository sessionRepository;

    @Autowired
    private AcousticWindowRepository windowRepository;

    @Test
    void createsPersistsAndRetrievesSyntheticMeasurement() {
        SessionMeasurementsResponse created = demoMeasurementService.createDemoSession();

        assertThat(created.sessionId()).isNotNull();
        assertThat(created.sampleRateHz()).isEqualTo(48_000);
        assertThat(created.measurements()).hasSize(150);
        assertThat(created.measurements().getFirst().synthetic()).isTrue();
        assertThat(created.measurements().getFirst().calibrated()).isFalse();
        // O simulador atravessa a quantização PCM 16-bit antes de calcular as métricas.
        assertThat(created.measurements().getFirst().rms()).isCloseTo(0.353_553, org.assertj.core.data.Offset.offset(0.000_01));
        assertThat(created.measurements().getFirst().bands()).hasSize(4);
        assertThat(created.analysis().persistentTonalComponents()).hasSize(1);
        assertThat(sessionRepository.findById(created.sessionId())).isPresent();
        assertThat(windowRepository.findBySessionIdOrderBySequenceAsc(created.sessionId())).hasSize(150);

        SessionMeasurementsResponse retrieved = demoMeasurementService.getSessionMeasurements(created.sessionId());

        assertThat(retrieved).isEqualTo(created);
    }

    @Test
    void generatesConfigurableWindowsThroughThePcmPipeline() {
        SessionMeasurementsResponse created = demoMeasurementService.createDemoSession(new DemoSessionRequest(
                4_000.0, 0.4, 500, 100, 0.0, 0.2, 2, null, null));

        assertThat(created.measurements()).hasSize(5);
        assertThat(created.analysis().intensityVariationDb()).isNotNull();
        assertThat(created.analysis().abruptEventCount()).isEqualTo(2);
        assertThat(created.analysis().persistentTonalComponents()).singleElement()
                .satisfies(tone -> assertThat(tone.frequencyHz()).isCloseTo(4_000.0, org.assertj.core.data.Offset.offset(10.0)));
    }

    @Test
    void keepsAnAdditionalToneWhenTheBaseFrequencyIsStronger() {
        SessionMeasurementsResponse created = demoMeasurementService.createDemoSession(new DemoSessionRequest(
                1_000.0, 0.5, 500, 100, 0.0, 0.0, 0, 4_000.0, 0.15));

        assertThat(created.analysis().persistentTonalComponents())
                .extracting(tone -> tone.frequencyHz())
                .anySatisfy(frequency -> assertThat(frequency).isCloseTo(1_000.0, org.assertj.core.data.Offset.offset(10.0)))
                .anySatisfy(frequency -> assertThat(frequency).isCloseTo(4_000.0, org.assertj.core.data.Offset.offset(10.0)));
    }
}
