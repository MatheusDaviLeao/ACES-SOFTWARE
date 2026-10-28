package br.usp.aces.service;

import static org.assertj.core.api.Assertions.assertThat;

import br.usp.aces.dto.SessionMeasurementsResponse;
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
        assertThat(created.measurements()).hasSize(1);
        assertThat(created.measurements().getFirst().synthetic()).isTrue();
        assertThat(created.measurements().getFirst().calibrated()).isFalse();
        assertThat(created.measurements().getFirst().rms()).isCloseTo(0.353_553, org.assertj.core.data.Offset.offset(0.000_001));
        assertThat(created.measurements().getFirst().bands()).hasSize(4);
        assertThat(sessionRepository.findById(created.sessionId())).isPresent();
        assertThat(windowRepository.findBySessionIdOrderBySequenceAsc(created.sessionId())).hasSize(1);

        SessionMeasurementsResponse retrieved = demoMeasurementService.getSessionMeasurements(created.sessionId());

        assertThat(retrieved).isEqualTo(created);
    }
}
