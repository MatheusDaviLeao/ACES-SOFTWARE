package br.usp.aces.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.nio.file.Path;
import java.nio.file.Files;
import java.time.Instant;
import java.util.Optional;

import br.usp.aces.config.YamnetProperties;
import br.usp.aces.model.Establishment;
import br.usp.aces.model.MeasurementQuality;
import br.usp.aces.model.SoundEvent;
import br.usp.aces.repository.EstablishmentRepository;
import br.usp.aces.repository.SoundEventRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class EfficientAtSoundServiceTest {
    @Test
    void loadsAndRunsRealOnnxModelWhenProvisioned() {
        Path model = Path.of("models/efficientat-mn04-3s.onnx");
        org.junit.jupiter.api.Assumptions.assumeTrue(Files.isRegularFile(model));
        var classifier = new EfficientAtOnnxClassifier(true, model.toString());
        try {
            assertThat(classifier.isAvailable()).isTrue();
            float[] scores = classifier.classify(new float[EfficientAtOnnxClassifier.WINDOW_SAMPLES]);
            assertThat(scores).hasSize(527);
            for (float score : scores) assertThat(score).isBetween(0f, 1f);
        } finally { classifier.close(); }
    }

    @Test
    void realModelConsumesPcmThroughTheSameLiveAndVideoPath() {
        Path model = Path.of("models/efficientat-mn04-3s.onnx");
        org.junit.jupiter.api.Assumptions.assumeTrue(Files.isRegularFile(model));
        var classifier = new EfficientAtOnnxClassifier(true, model.toString());
        var properties = new YamnetProperties();
        properties.setClassMapPath(Path.of("models/yamnet_class_map.csv"));
        try {
            var service = new EfficientAtSoundService(classifier, new SoundEventAnalysisService(properties), properties,
                    mock(EstablishmentRepository.class), mock(SoundEventRepository.class), Runnable::run,
                    "models/audioset_class_map_527.csv", 0.15);
            assertThat(service.isAvailable()).isTrue();
            byte[] pcm = new byte[48_000 * 3 * 2];
            for (int i = 0; i < pcm.length / 2; i++) {
                short sample = (short) (12000 * Math.sin(2 * Math.PI * 1000 * i / 48000));
                pcm[2 * i] = (byte) sample; pcm[2 * i + 1] = (byte) (sample >>> 8);
            }
            assertThat(service.detect(pcm)).isNotNull();
        } finally { classifier.close(); }
    }
    @Test
    void mapsAudioSetBabyCryAndKeepsLiveEpisodesSeparate() {
        var classifier = mock(EfficientAtOnnxClassifier.class);
        var establishments = mock(EstablishmentRepository.class);
        var repository = mock(SoundEventRepository.class);
        var properties = new YamnetProperties();
        properties.setClassMapPath(Path.of("models/yamnet_class_map.csv"));
        properties.setThreshold(0.15);
        when(classifier.isAvailable()).thenReturn(true);
        float[] baby = new float[527]; baby[23] = 0.8f;
        when(classifier.classify(any())).thenReturn(baby);
        when(establishments.findById(1L)).thenReturn(Optional.of(mock(Establishment.class)));
        var service = new EfficientAtSoundService(classifier, new SoundEventAnalysisService(properties), properties,
                establishments, repository, Runnable::run, "models/audioset_class_map_527.csv", 0.15);
        Instant start = Instant.parse("2026-01-01T00:00:00Z");
        service.openSession(2, 1, 3);
        for (int i = 0; i < 30; i++) service.accept(2, 3, start.plusMillis(i * 100), new byte[9600], MeasurementQuality.VALID);
        var active = service.activeForSession(3);
        assertThat(active).hasSize(1);
        assertThat(active.getFirst().className()).isEqualTo("Choro de bebê");
        assertThat(active.getFirst().modelVersion()).startsWith("efficientat");
        service.complete(2, 3);
        @SuppressWarnings("unchecked") ArgumentCaptor<Iterable<SoundEvent>> saved = ArgumentCaptor.forClass(Iterable.class);
        verify(repository).saveAll(saved.capture());
        SoundEvent event = saved.getValue().iterator().next();
        assertThat(event.getClassName()).isEqualTo("Choro de bebê");
        assertThat(event.getClassIndex()).isEqualTo(23);
        assertThat(event.getStartedAt()).isEqualTo(start);
        assertThat(event.getEndedAt()).isEqualTo(start.plusSeconds(3));
        assertThat(event.getModelVersion()).startsWith("efficientat");
        assertThat(service.activeForSession(3)).isEmpty();
    }

    @Test
    void resamplesMonoPcmToExpectedLengthAndLevel() {
        byte[] pcm = new byte[48_000 * 2];
        for (int i = 0; i < pcm.length; i += 2) { pcm[i] = 0; pcm[i + 1] = 64; }
        float[] result = AudioClassifierPipeline.mono48kToMono32k(pcm);
        assertThat(result).hasSize(32_000);
        assertThat(result[100]).isCloseTo(0.5f, org.assertj.core.data.Offset.offset(0.001f));
    }

    @Test
    void suppressesFrequenciesAboveTheNewNyquistLimit() {
        byte[] pcm = new byte[48_000 * 2];
        for (int i = 0; i < 48_000; i++) {
            short sample = (short) (16000 * Math.sin(2 * Math.PI * 20_000 * i / 48_000));
            pcm[2 * i] = (byte) sample; pcm[2 * i + 1] = (byte) (sample >>> 8);
        }
        float[] result = AudioClassifierPipeline.mono48kToMono32k(pcm);
        double energy = 0;
        for (int i = 100; i < result.length - 100; i++) energy += result[i] * result[i];
        assertThat(Math.sqrt(energy / (result.length - 200))).isLessThan(0.02);
    }

    @Test
    void simulatedVideoUsesTheSameClassesAndClipsItsLastWindow() {
        var classifier = mock(EfficientAtOnnxClassifier.class);
        var establishments = mock(EstablishmentRepository.class);
        var repository = mock(SoundEventRepository.class);
        var properties = new YamnetProperties();
        properties.setClassMapPath(Path.of("models/yamnet_class_map.csv"));
        float[] baby = new float[527]; baby[23] = 0.9f;
        when(classifier.isAvailable()).thenReturn(true);
        when(classifier.classify(any())).thenReturn(baby);
        when(establishments.findById(1L)).thenReturn(Optional.of(mock(Establishment.class)));
        var service = new EfficientAtSoundService(classifier, new SoundEventAnalysisService(properties), properties,
                establishments, repository, Runnable::run, "models/audioset_class_map_527.csv", 0.15);
        Instant start = Instant.parse("2026-01-01T00:00:00Z");
        service.analyzeVideo(1, 3, new byte[48_000 * 2 * 4], start);
        @SuppressWarnings("unchecked") ArgumentCaptor<Iterable<SoundEvent>> saved = ArgumentCaptor.forClass(Iterable.class);
        verify(repository).saveAll(saved.capture());
        SoundEvent event = saved.getValue().iterator().next();
        assertThat(event.getSource()).isEqualTo("VIDEO_IMPORT");
        assertThat(event.getClassName()).isEqualTo("Choro de bebê");
        assertThat(event.getClassIndex()).isEqualTo(23);
        assertThat(event.getStartedAt()).isEqualTo(start);
        assertThat(event.getEndedAt()).isEqualTo(start.plusSeconds(4));
        verify(classifier, times(2)).classify(any());
    }
}
