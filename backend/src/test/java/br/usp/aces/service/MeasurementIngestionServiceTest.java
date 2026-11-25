package br.usp.aces.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.Base64;

import br.usp.aces.dto.IngestPcmWindowRequest;
import br.usp.aces.dto.MeasurementWindowResponse;
import br.usp.aces.dto.SessionMeasurementsResponse;
import br.usp.aces.dsp.Pcm16LittleEndianEncoder;
import br.usp.aces.dsp.SineWaveGenerator;
import br.usp.aces.model.Device;
import br.usp.aces.model.DeviceStatus;
import br.usp.aces.model.Establishment;
import br.usp.aces.repository.DeviceRepository;
import br.usp.aces.repository.EstablishmentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MeasurementIngestionServiceTest {
    @Autowired
    private MeasurementIngestionService measurementIngestionService;

    @Autowired
    private EstablishmentRepository establishmentRepository;

    @Autowired
    private DeviceRepository deviceRepository;

    @Test
    void processesBase64PcmAndRejectsSequenceGaps() {
        Establishment establishment = establishmentRepository.save(new Establishment("Estabelecimento de teste"));
        Device device = deviceRepository.save(new Device(establishment, "test-device", "hardware-test", DeviceStatus.ACTIVE, "0000232C"));
        Instant capturedAt = Instant.parse("2026-10-28T12:00:00Z");
        SessionMeasurementsResponse session = measurementIngestionService.createSession(device.getId(), capturedAt);
        byte[] pcm = new Pcm16LittleEndianEncoder().encode(
                new SineWaveGenerator().generate(1_000.0, 0.5, 48_000, 4_800));

        MeasurementWindowResponse window = measurementIngestionService.ingestWindow(session.sessionId(),
                new IngestPcmWindowRequest(1, capturedAt, Base64.getEncoder().encodeToString(pcm)));

        assertThat(window.synthetic()).isFalse();
        assertThat(window.dominantFrequencyHz()).isCloseTo(1_000.0, org.assertj.core.data.Offset.offset(10.0));
        assertThat(window.abruptEvent()).isFalse();
        assertThatThrownBy(() -> measurementIngestionService.ingestWindow(session.sessionId(),
                new IngestPcmWindowRequest(3, capturedAt.plusMillis(100), Base64.getEncoder().encodeToString(pcm))))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(error -> ((ResponseStatusException) error).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
    }
}
