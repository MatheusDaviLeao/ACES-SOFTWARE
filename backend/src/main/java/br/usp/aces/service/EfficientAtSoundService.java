package br.usp.aces.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

import br.usp.aces.config.YamnetProperties;
import br.usp.aces.dto.SoundEventResponse;
import br.usp.aces.model.Establishment;
import br.usp.aces.model.MeasurementQuality;
import br.usp.aces.model.SoundEvent;
import br.usp.aces.repository.EstablishmentRepository;
import br.usp.aces.repository.SoundEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Segunda pipeline de classificação, isolada por sessão e por modelo. */
@Service
public class EfficientAtSoundService {
    private static final Logger log = LoggerFactory.getLogger(EfficientAtSoundService.class);
    private static final int WINDOW_BYTES = 48_000 * 3 * 2;
    private static final int HOP_BYTES = 48_000 * 2;
    private static final int MAX_QUEUE = 4;
    private static final Duration GAP = Duration.ofSeconds(2);
    private final EfficientAtOnnxClassifier classifier;
    private final SoundEventAnalysisService analysis;
    private final EstablishmentRepository establishments;
    private final SoundEventRepository events;
    private final Executor executor;
    private final Map<Integer, SoundEventAnalysisService.ClassLabel> yamLabels;
    private final int[] yamToAudioSet;
    private final boolean mapsValid;
    private final double threshold;
    private final Map<Key, Stream> streams = new ConcurrentHashMap<>();

    public EfficientAtSoundService(EfficientAtOnnxClassifier classifier, SoundEventAnalysisService analysis,
            YamnetProperties properties, EstablishmentRepository establishments, SoundEventRepository events,
            @Qualifier("efficientAtExecutor") Executor executor,
            @Value("${aces.efficientat.class-map-path:models/audioset_class_map_527.csv}") String classMapPath,
            @Value("${aces.efficientat.threshold:0.15}") double threshold) {
        this.classifier = classifier; this.analysis = analysis; this.establishments = establishments;
        this.events = events; this.executor = executor; this.threshold = threshold;
        Map<Integer, SoundEventAnalysisService.ClassLabel> yam = Map.of();
        int[] mapping = new int[521]; Arrays.fill(mapping, -1);
        boolean valid = false;
        try {
            yam = readLabels(properties.getClassMapPath());
            Map<Integer, SoundEventAnalysisService.ClassLabel> audioSet = readLabels(Path.of(classMapPath));
            if (yam.size() != 521 || audioSet.size() != 527) throw new IOException("Tamanho incorreto dos mapas de classes");
            Map<String, Integer> byMid = new HashMap<>();
            audioSet.forEach((index, label) -> byMid.put(label.mid(), index));
            yam.forEach((index, label) -> mapping[index] = byMid.getOrDefault(label.mid(), -1));
            valid = true;
        } catch (IOException | RuntimeException ex) {
            log.warn("Mapas de classes EfficientAT indisponíveis: {}", ex.getMessage());
        }
        yamLabels = Map.copyOf(yam); yamToAudioSet = mapping; mapsValid = valid;
    }

    private static Map<Integer, SoundEventAnalysisService.ClassLabel> readLabels(Path path) throws IOException {
        Map<Integer, SoundEventAnalysisService.ClassLabel> result = new HashMap<>();
        try (var lines = Files.lines(path)) {
            lines.skip(1).forEach(line -> {
                String[] parts = line.split(",", 3);
                if (parts.length == 3) result.put(Integer.parseInt(parts[0]), new SoundEventAnalysisService.ClassLabel(parts[1], parts[2]));
            });
        }
        return result;
    }

    public boolean isAvailable() { return classifier.isAvailable() && mapsValid; }

    List<SoundEventAnalysisService.FrameSoundDetection> detect(byte[] pcm) {
        float[] scores = classifier.classify(AudioClassifierPipeline.mono48kToMono32k(pcm));
        float[] aligned = new float[521];
        for (int i = 0; i < aligned.length; i++) if (yamToAudioSet[i] >= 0) aligned[i] = scores[yamToAudioSet[i]];
        return analysis.detectFrame(aligned, yamLabels, threshold).stream().map(d ->
                new SoundEventAnalysisService.FrameSoundDetection(d.group(), yamToAudioSet[d.classIndex()],
                        d.classMid(), d.className(), d.score())).toList();
    }

    public void openSession(long deviceId, long establishmentId, long sessionId) {
        if (isAvailable()) streams.put(new Key(deviceId, sessionId), new Stream(establishmentId, sessionId));
    }

    public void accept(long deviceId, long sessionId, Instant capturedAt, byte[] pcm, MeasurementQuality quality) {
        Stream stream = streams.get(new Key(deviceId, sessionId));
        if (stream == null) return;
        synchronized (stream) {
            if (quality != MeasurementQuality.VALID) { stream.size = 0; stream.sinceFrame = 0; return; }
            int offset = 0;
            while (offset < pcm.length) {
                int length = Math.min(pcm.length - offset, WINDOW_BYTES - stream.size);
                System.arraycopy(pcm, offset, stream.buffer, stream.size, length);
                stream.size += length; stream.sinceFrame += length; offset += length;
                if (stream.size == WINDOW_BYTES && stream.sinceFrame >= HOP_BYTES) {
                    Instant end = capturedAt.plusNanos((long) offset / 2 * 1_000_000_000L / 48_000);
                    if (stream.queue.size() == MAX_QUEUE) { stream.queue.removeFirst(); log.warn("Fila EfficientAT cheia; quadro antigo descartado para dispositivo {}", deviceId); }
                    stream.queue.addLast(new Frame(stream.buffer.clone(), end.minusSeconds(3), end));
                    System.arraycopy(stream.buffer, HOP_BYTES, stream.buffer, 0, WINDOW_BYTES - HOP_BYTES);
                    stream.size -= HOP_BYTES; stream.sinceFrame = 0;
                }
            }
        }
        schedule(new Key(deviceId, sessionId), stream);
    }

    public void complete(long deviceId, long sessionId) {
        Key key = new Key(deviceId, sessionId); Stream stream = streams.get(key);
        if (stream == null) return;
        synchronized (stream) { stream.closing = true; }
        schedule(key, stream);
    }

    private void schedule(Key key, Stream stream) {
        synchronized (stream) {
            if (stream.processing || (stream.queue.isEmpty() && !stream.closing)) return;
            stream.processing = true;
        }
        try { executor.execute(() -> drain(key, stream)); }
        catch (RejectedExecutionException ex) { synchronized (stream) { stream.processing = false; } log.warn("Executor EfficientAT ocupado; nova janela tentará novamente"); }
    }

    private void drain(Key key, Stream stream) {
        try {
            for (;;) {
                Frame frame;
                synchronized (stream) { frame = stream.queue.pollFirst(); }
                if (frame == null) break;
                try { apply(stream, frame, detect(frame.pcm), "LIVE_UDP"); }
                catch (RuntimeException ex) { log.warn("Falha EfficientAT na sessão {}: {}", key.sessionId, ex.getMessage()); }
            }
        } finally {
            boolean closing;
            synchronized (stream) { stream.processing = false; closing = stream.closing && stream.queue.isEmpty(); }
            if (closing) { flush(stream, "LIVE_UDP"); streams.remove(key, stream); }
            else schedule(key, stream);
        }
    }

    /** Processa vídeo pela mesma janela e regra de episódios, sem conservar áudio após a análise. */
    public void analyzeVideo(long establishmentId, long sessionId, byte[] monoPcm, Instant startedAt) {
        if (!isAvailable()) return;
        Stream stream = new Stream(establishmentId, sessionId);
        int length = monoPcm.length;
        for (int offset = 0; offset < length; offset += HOP_BYTES) {
            int available = Math.min(WINDOW_BYTES, length - offset);
            if (available <= 0) break;
            byte[] window = new byte[WINDOW_BYTES];
            System.arraycopy(monoPcm, offset, window, 0, available);
            Instant start = startedAt.plusNanos((long) offset / 2 * 1_000_000_000L / 48_000);
            Instant end = start.plusNanos((long) available / 2 * 1_000_000_000L / 48_000);
            apply(stream, new Frame(window, start, end), detect(window), "VIDEO_IMPORT");
            if (offset + WINDOW_BYTES >= length) break;
        }
        flush(stream, "VIDEO_IMPORT");
    }

    private void apply(Stream stream, Frame frame, List<SoundEventAnalysisService.FrameSoundDetection> detections, String source) {
        Map<Integer, SoundEventAnalysisService.FrameSoundDetection> found = new HashMap<>();
        detections.forEach(d -> found.put(d.classIndex(), d));
        List<Episode> finished = new ArrayList<>();
        synchronized (stream) {
            for (var d : detections) {
                Episode episode = stream.active.get(d.classIndex());
                if (episode == null) stream.active.put(d.classIndex(), new Episode(d, frame.start, frame.end));
                else episode.extend(frame.end, d.score());
            }
            stream.active.entrySet().removeIf(entry -> {
                if (found.containsKey(entry.getKey()) || !frame.end.isAfter(entry.getValue().end.plus(GAP))) return false;
                finished.add(entry.getValue()); return true;
            });
        }
        persist(stream, finished, source);
    }

    private void flush(Stream stream, String source) {
        List<Episode> remaining;
        synchronized (stream) { remaining = new ArrayList<>(stream.active.values()); stream.active.clear(); }
        persist(stream, remaining, source);
    }

    private void persist(Stream stream, List<Episode> episodes, String source) {
        if (episodes.isEmpty()) return;
        Establishment establishment = establishments.findById(stream.establishmentId).orElse(null);
        if (establishment == null) return;
        events.saveAll(episodes.stream().map(e -> new SoundEvent(establishment, stream.sessionId, source,
                e.detection.classIndex(), e.detection.classMid(), e.detection.className(), e.detection.group(),
                e.start, e.end, e.max, e.sum / e.count, EfficientAtOnnxClassifier.MODEL_VERSION, "VALID")).toList());
    }

    public List<SoundEventResponse> activeForSession(long sessionId) {
        Instant now = Instant.now();
        List<SoundEventResponse> result = new ArrayList<>();
        streams.forEach((key, stream) -> {
            if (key.sessionId != sessionId) return;
            synchronized (stream) {
                stream.active.values().forEach(e -> result.add(new SoundEventResponse(
                        -((sessionId * 1000L) + e.detection.classIndex() + 1_000_000_000L),
                        "Possível " + e.detection.className() + " em andamento na captura acústica.", e.detection.group(),
                        e.detection.className(), e.start, now, Math.max(0, Duration.between(e.start, now).toMillis() / 1000.0),
                        e.max, "LIVE_UDP_ACTIVE", EfficientAtOnnxClassifier.MODEL_VERSION)));
            }
        });
        return result;
    }

    private record Key(long deviceId, long sessionId) { }
    private record Frame(byte[] pcm, Instant start, Instant end) { }
    private static final class Stream {
        final long establishmentId, sessionId; final byte[] buffer = new byte[WINDOW_BYTES];
        final ArrayDeque<Frame> queue = new ArrayDeque<>(); final Map<Integer, Episode> active = new HashMap<>();
        int size, sinceFrame; boolean processing, closing;
        Stream(long establishmentId, long sessionId) { this.establishmentId = establishmentId; this.sessionId = sessionId; }
    }
    private static final class Episode {
        final SoundEventAnalysisService.FrameSoundDetection detection; final Instant start;
        Instant end; double max, sum; int count;
        Episode(SoundEventAnalysisService.FrameSoundDetection detection, Instant start, Instant end) {
            this.detection = detection; this.start = start; this.end = end; max = sum = detection.score(); count = 1;
        }
        void extend(Instant until, double score) { if (until.isAfter(end)) end = until; max = Math.max(max, score); sum += score; count++; }
    }
}
