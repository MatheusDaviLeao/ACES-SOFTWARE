package br.usp.aces.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;

import br.usp.aces.config.YamnetProperties;
import org.junit.jupiter.api.Test;

class SoundEventAnalysisServiceTest {

    @Test
    void ignoresMusicForLiveAndImportedAudio() {
        YamnetProperties properties = new YamnetProperties();
        properties.setThreshold(0.15);
        SoundEventAnalysisService service = new SoundEventAnalysisService(properties);
        float[][] scores = new float[2][521];
        scores[0][132] = scores[1][132] = 0.99f;
        assertThat(service.detectFrame(scores[0], Map.of())).isEmpty();
        assertThat(service.aggregate(scores, Map.of(), Instant.parse("2026-01-01T00:00:00Z"))).isEmpty();
    }

    @Test
    void requiresTemporalPersistenceAndMergesConsecutiveFramesIntoOneEvent() {
        YamnetProperties properties = new YamnetProperties();
        properties.setThreshold(0.5);
        SoundEventAnalysisService service = new SoundEventAnalysisService(properties);
        float[][] scores = new float[5][521];
        scores[1][371] = 0.72f;
        scores[2][371] = 0.88f;
        scores[4][371] = 0.95f; // isolado: não deve virar evento

        Instant startedAt = Instant.parse("2026-01-01T12:00:00Z");
        var events = service.aggregate(scores, Map.of(371,
                new SoundEventAnalysisService.ClassLabel("/m/01j4z", "Engine")), startedAt);

        assertThat(events).hasSize(1);
        var event = events.getFirst();
        assertThat(event.group()).isEqualTo("Equipamentos e motores");
        assertThat(event.className()).isEqualTo("Aspirador de pó");
        assertThat(event.maxScore()).isCloseTo(0.88, org.assertj.core.data.Offset.offset(0.001));
        assertThat(event.startedAt()).isEqualTo(startedAt.plusMillis(480));
        assertThat(event.endedAt()).isEqualTo(startedAt.plusMillis(1_920));
    }

    @Test
    void mergesTheSameClassWhenOnlyShortScoreGapsSeparateIt() {
        YamnetProperties properties = new YamnetProperties();
        properties.setThreshold(0.5);
        SoundEventAnalysisService service = new SoundEventAnalysisService(properties);
        float[][] scores = new float[8][521];
        scores[1][20] = scores[2][20] = 0.8f;
        scores[5][20] = scores[6][20] = 0.8f; // duas janelas sem confirmação: lacuna curta

        Instant startedAt = Instant.parse("2026-01-01T12:00:00Z");
        var events = service.aggregate(scores, Map.of(20,
                new SoundEventAnalysisService.ClassLabel("/t/dd00002", "Baby cry, infant cry")), startedAt);

        assertThat(events).hasSize(1);
        assertThat(events.getFirst().className()).isEqualTo("Choro de bebê");
        assertThat(events.getFirst().startedAt()).isEqualTo(startedAt.plusMillis(480));
        assertThat(events.getFirst().endedAt()).isEqualTo(startedAt.plusMillis(3_840));
    }
}
