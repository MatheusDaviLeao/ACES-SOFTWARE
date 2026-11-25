package br.usp.aces.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.Executor;

import br.usp.aces.config.YamnetProperties;
import br.usp.aces.model.Establishment;
import br.usp.aces.model.MeasurementQuality;
import br.usp.aces.model.SoundEvent;
import br.usp.aces.repository.EstablishmentRepository;
import br.usp.aces.repository.SoundEventRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RealtimeSoundEventServiceTest {

    @Test
    void storesOneEpisodeOnlyAfterTheContinuousDetectionEnds() {
        YamnetProperties properties = new YamnetProperties();
        properties.setEnabled(true);
        properties.setClassMapPath(Path.of("models/yamnet_class_map.csv"));
        YamnetOnnxClassifier classifier = mock(YamnetOnnxClassifier.class);
        when(classifier.isAvailable()).thenReturn(true);
        float[][] detected = new float[][] { scores(20, 0.8f) };
        float[][] silence = new float[][] { new float[521] };
        when(classifier.classify(any(float[].class))).thenReturn(detected, detected, silence);

        EstablishmentRepository establishments = mock(EstablishmentRepository.class);
        when(establishments.findById(7L)).thenReturn(Optional.of(new Establishment("Local de teste")));
        SoundEventRepository events = mock(SoundEventRepository.class);
        Executor sameThread = Runnable::run;
        RealtimeSoundEventService service = new RealtimeSoundEventService(properties, classifier,
                new SoundEventAnalysisService(properties), establishments, events, sameThread);

        service.openSession(3L, 7L, 99L);
        Instant start = Instant.parse("2026-01-01T12:00:00Z");
        byte[] pcm100ms = new byte[9_600];
        for (int index = 0; index < 45; index++) {
            service.acceptPcmWindow(3L, 99L, start.plusMillis(index * 100L), pcm100ms, MeasurementQuality.VALID);
        }

        @SuppressWarnings({ "rawtypes", "unchecked" })
        ArgumentCaptor<Iterable<SoundEvent>> saved = ArgumentCaptor.forClass((Class) Iterable.class);
        verify(events, times(1)).saveAll(saved.capture());
        assertThat(saved.getValue()).hasSize(1);
        SoundEvent event = saved.getValue().iterator().next();
        assertThat(event.getClassName()).isEqualTo("Choro de bebê");
        assertThat(event.getSource()).isEqualTo("LIVE_UDP");
        assertThat(event.getEndedAt()).isAfter(event.getStartedAt());
    }

    private static float[] scores(int classIndex, float score) {
        float[] scores = new float[521];
        scores[classIndex] = score;
        return scores;
    }
}
