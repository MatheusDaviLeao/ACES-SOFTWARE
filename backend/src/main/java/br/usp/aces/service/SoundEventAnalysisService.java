package br.usp.aces.service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.usp.aces.config.YamnetProperties;
import org.springframework.stereotype.Service;

@Service
public class SoundEventAnalysisService {
    private static final double FRAME_STEP_SECONDS = 0.48;
    private static final double FRAME_DURATION_SECONDS = 0.96;
    /** Pequenas quedas de escore entre janelas não encerram um episódio contínuo. */
    private static final Duration MAX_EPISODE_GAP = Duration.ofSeconds(2);
    private static final Map<Integer, SelectedClass> SELECTED = Map.ofEntries(
            Map.entry(390, selected("Alarmes e sinais", "Sirene")), Map.entry(393, selected("Alarmes e sinais", "Alarme de fumaça")),
            Map.entry(394, selected("Alarmes e sinais", "Alarme de incêndio")), Map.entry(475, selected("Bipes e sinais eletrônicos", "Bipe eletrônico")),
            Map.entry(371, selected("Equipamentos e motores", "Aspirador de pó")), Map.entry(363, selected("Equipamentos e motores", "Liquidificador")),
            Map.entry(337, selected("Equipamentos e motores", "Motor")), Map.entry(367, selected("Equipamentos e motores", "Secador de cabelo")),
            Map.entry(418, selected("Obras e ferramentas", "Ferramenta elétrica")), Map.entry(419, selected("Obras e ferramentas", "Furadeira")),
            Map.entry(414, selected("Obras e ferramentas", "Martelete")), Map.entry(70, selected("Latidos", "Latido")),
            Map.entry(20, selected("Choro infantil", "Choro de bebê")), Map.entry(6, selected("Gritos", "Grito")),
            Map.entry(11, selected("Gritos", "Grito intenso")), Map.entry(2, selected("Conversas e pessoas", "Conversa")),
            Map.entry(64, selected("Conversas e pessoas", "Multidão")), Map.entry(65, selected("Conversas e pessoas", "Murmúrio de pessoas")),
            Map.entry(321, selected("Trânsito", "Ruído de trânsito")), Map.entry(368, selected("Descarga", "Descarga")));

    private final YamnetProperties properties;

    public SoundEventAnalysisService(YamnetProperties properties) { this.properties = properties; }

    public List<DetectedSoundEvent> aggregate(float[][] scores, Map<Integer, ClassLabel> labels, Instant startedAt) {
        Map<String, List<FrameDetection>> byGroup = new LinkedHashMap<>();
        for (int frame = 0; frame < scores.length; frame++) {
            Map<String, FrameDetection> winners = new LinkedHashMap<>();
            for (Map.Entry<Integer, SelectedClass> entry : SELECTED.entrySet()) {
                int index = entry.getKey();
                float score = scores[frame][index];
                FrameDetection current = winners.get(entry.getValue().group());
                if (current == null || score > current.score()) winners.put(entry.getValue().group(), new FrameDetection(index, score));
            }
            for (Map.Entry<String, FrameDetection> winner : winners.entrySet()) {
                byGroup.computeIfAbsent(winner.getKey(), ignored -> new ArrayList<>()).add(winner.getValue());
            }
        }
        List<DetectedSoundEvent> events = new ArrayList<>();
        for (Map.Entry<String, List<FrameDetection>> group : byGroup.entrySet()) {
            List<FrameDetection> frames = group.getValue();
            int start = -1;
            for (int index = 0; index < frames.size(); index++) {
                boolean detected = frames.get(index).score() >= properties.getThreshold()
                        && ((index > 0 && frames.get(index - 1).score() >= properties.getThreshold())
                        || (index + 1 < frames.size() && frames.get(index + 1).score() >= properties.getThreshold()));
                if (detected && start < 0) start = index;
                if (start >= 0 && (!detected || index == frames.size() - 1)) {
                    int end = detected ? index : index - 1;
                    FrameDetection strongest = frames.subList(start, end + 1).stream().max(java.util.Comparator.comparing(FrameDetection::score)).orElseThrow();
                    double average = frames.subList(start, end + 1).stream().mapToDouble(FrameDetection::score).average().orElse(0.0);
                    ClassLabel label = labels.get(strongest.classIndex());
                    events.add(new DetectedSoundEvent(group.getKey(), strongest.classIndex(), label.mid(), SELECTED.get(strongest.classIndex()).name(),
                            startedAt.plusMillis(Math.round(start * FRAME_STEP_SECONDS * 1000)),
                            startedAt.plusMillis(Math.round((end * FRAME_STEP_SECONDS + FRAME_DURATION_SECONDS) * 1000)),
                            strongest.score(), average));
                    start = -1;
                }
            }
        }
        return mergeNearbyEpisodes(events);
    }

    /**
     * Seleciona, em um único quadro do YAMNet, a classe mais provável de cada
     * grupo que o ACES acompanha. É usada pela captura UDP, que recebe o áudio
     * continuamente e não pode esperar um arquivo inteiro para agregar eventos.
     */
    public List<FrameSoundDetection> detectFrame(float[] scores, Map<Integer, ClassLabel> labels) {
        return detectFrame(scores, labels, properties.getThreshold());
    }

    public List<FrameSoundDetection> detectFrame(float[] scores, Map<Integer, ClassLabel> labels, double threshold) {
        Map<String, FrameDetection> winners = new LinkedHashMap<>();
        for (Map.Entry<Integer, SelectedClass> entry : SELECTED.entrySet()) {
            int index = entry.getKey();
            if (index >= scores.length) continue;
            float score = scores[index];
            FrameDetection current = winners.get(entry.getValue().group());
            if (current == null || score > current.score()) winners.put(entry.getValue().group(), new FrameDetection(index, score));
        }
        return winners.values().stream()
                .filter(detection -> detection.score() >= threshold)
                .map(detection -> {
                    SelectedClass selected = SELECTED.get(detection.classIndex());
                    ClassLabel label = labels.getOrDefault(detection.classIndex(),
                            new ClassLabel("unknown-" + detection.classIndex(), selected.name()));
                    return new FrameSoundDetection(selected.group(), detection.classIndex(), label.mid(), selected.name(), detection.score());
                }).toList();
    }

    private List<DetectedSoundEvent> mergeNearbyEpisodes(List<DetectedSoundEvent> events) {
        List<DetectedSoundEvent> sorted = events.stream().sorted(java.util.Comparator
                .comparingInt(DetectedSoundEvent::classIndex).thenComparing(DetectedSoundEvent::startedAt)).toList();
        List<DetectedSoundEvent> merged = new ArrayList<>();
        for (DetectedSoundEvent next : sorted) {
            if (merged.isEmpty()) { merged.add(next); continue; }
            DetectedSoundEvent previous = merged.getLast();
            if (previous.classIndex() == next.classIndex()
                    && !next.startedAt().isAfter(previous.endedAt().plus(MAX_EPISODE_GAP))) {
                double previousSeconds = Duration.between(previous.startedAt(), previous.endedAt()).toMillis() / 1000.0;
                double nextSeconds = Duration.between(next.startedAt(), next.endedAt()).toMillis() / 1000.0;
                double average = (previous.averageScore() * previousSeconds + next.averageScore() * nextSeconds)
                        / Math.max(0.001, previousSeconds + nextSeconds);
                merged.set(merged.size() - 1, new DetectedSoundEvent(previous.group(), previous.classIndex(), previous.classMid(),
                        previous.className(), previous.startedAt(), next.endedAt(), Math.max(previous.maxScore(), next.maxScore()), average));
            } else merged.add(next);
        }
        return merged.stream().sorted(java.util.Comparator.comparing(DetectedSoundEvent::startedAt)).toList();
    }

    public record ClassLabel(String mid, String name) { }
    public record DetectedSoundEvent(String group, int classIndex, String classMid, String className, Instant startedAt,
            Instant endedAt, double maxScore, double averageScore) { }
    public record FrameSoundDetection(String group, int classIndex, String classMid, String className, double score) { }
    private static SelectedClass selected(String group, String name) { return new SelectedClass(group, name); }
    private record SelectedClass(String group, String name) { }
    private record FrameDetection(int classIndex, float score) { }
}
