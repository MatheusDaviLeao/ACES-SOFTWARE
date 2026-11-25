package br.usp.aces.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import br.usp.aces.config.YamnetProperties;
import br.usp.aces.model.SoundEvent;
import br.usp.aces.repository.DeviceRepository;
import br.usp.aces.repository.EstablishmentRepository;
import br.usp.aces.repository.SoundEventRepository;
import org.junit.jupiter.api.Test;

class MultiModelEventMergeTest {
    @Test
    void neverMergesEventsFromDifferentModels() {
        var repository = mock(SoundEventRepository.class);
        var first = event(1, "yamnet-onnx", Instant.parse("2026-01-01T00:00:00Z"));
        var second = event(2, "efficientat-mn04", Instant.parse("2026-01-01T00:00:00Z"));
        when(repository.findByMeasurementSessionIdOrderByStartedAtDesc(12L)).thenReturn(List.of(first, second));
        var service = new VideoSoundImportService(new YamnetProperties(), mock(YamnetOnnxClassifier.class),
                mock(SoundEventAnalysisService.class), repository, mock(EstablishmentRepository.class),
                mock(DeviceRepository.class), mock(DeviceCodeService.class), mock(MeasurementIngestionService.class),
                mock(SimulationEnvironmentService.class), Runnable::run);
        var result = service.listForAdminSession(12L);
        assertThat(result).hasSize(2);
        assertThat(result).extracting(e -> e.modelVersion()).containsExactlyInAnyOrder("yamnet-onnx", "efficientat-mn04");
    }

    private SoundEvent event(long id, String model, Instant start) {
        var event = mock(SoundEvent.class);
        when(event.getId()).thenReturn(id);
        when(event.getModelVersion()).thenReturn(model);
        when(event.getSource()).thenReturn("LIVE_UDP");
        when(event.getClassIndex()).thenReturn(20);
        when(event.getClassName()).thenReturn("Choro de bebê");
        when(event.getDisplayGroup()).thenReturn("Choro infantil");
        when(event.getStartedAt()).thenReturn(start);
        when(event.getEndedAt()).thenReturn(start.plusSeconds(3));
        return event;
    }
}
