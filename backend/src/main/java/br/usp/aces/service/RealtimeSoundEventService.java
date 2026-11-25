package br.usp.aces.service;

import java.io.IOException;
import java.nio.file.Files;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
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
import org.springframework.stereotype.Service;

/**
 * Classifica a captura UDP enquanto ela chega. Cada fluxo mantém somente a
 * janela YAMNet atual (0,96 s a 16 kHz) e uma pequena fila de inferências: a
 * duração da sessão não altera o consumo de memória.
 */
@Service
public class RealtimeSoundEventService {
    private static final Logger logger = LoggerFactory.getLogger(RealtimeSoundEventService.class);
    private static final int INPUT_SAMPLE_RATE = 48_000;
    private static final int YAMNET_SAMPLE_RATE = 16_000;
    private static final int WINDOW_SAMPLES = 15_360; // 0,96 s
    private static final int HOP_SAMPLES = 7_680; // 0,48 s
    private static final Duration WINDOW_DURATION = Duration.ofMillis(960);
    private static final Duration MAX_EPISODE_GAP = Duration.ofSeconds(2);
    private static final String MODEL_VERSION = "yamnet-onnx-audiomagic-f25b741";
    private static final int MAX_PENDING_FRAMES = 8;

    private final YamnetProperties properties;
    private final YamnetOnnxClassifier classifier;
    private final SoundEventAnalysisService analysisService;
    private final EstablishmentRepository establishmentRepository;
    private final SoundEventRepository eventRepository;
    private final Executor executor;
    private final Map<StreamKey, StreamState> streams = new ConcurrentHashMap<>();
    private volatile Map<Integer, SoundEventAnalysisService.ClassLabel> classMap;

    public RealtimeSoundEventService(YamnetProperties properties, YamnetOnnxClassifier classifier,
            SoundEventAnalysisService analysisService, EstablishmentRepository establishmentRepository,
            SoundEventRepository eventRepository, @Qualifier("soundClassifierExecutor") Executor executor) {
        this.properties = properties;
        this.classifier = classifier;
        this.analysisService = analysisService;
        this.establishmentRepository = establishmentRepository;
        this.eventRepository = eventRepository;
        this.executor = executor;
    }

    public void openSession(long deviceId, long establishmentId, long sessionId) {
        if (!isEnabled()) return;
        streams.put(new StreamKey(deviceId, sessionId), new StreamState(establishmentId, sessionId));
    }

    /** Recebe uma janela PCM mono de 48 kHz já validada pela ingestão UDP. */
    public void acceptPcmWindow(long deviceId, long sessionId, Instant capturedAt, byte[] pcm, MeasurementQuality quality) {
        if (!isEnabled() || quality != MeasurementQuality.VALID) return;
        StreamState state = streams.get(new StreamKey(deviceId, sessionId));
        if (state == null) return;
        float[] mono16k = downsample48kTo16k(pcm);
        Instant windowEndedAt = capturedAt.plusNanos((long) pcm.length / Short.BYTES * 1_000_000_000L / INPUT_SAMPLE_RATE);
        ClassificationFrame frame = state.append(mono16k, windowEndedAt);
        if (frame != null) enqueue(new StreamKey(deviceId, sessionId), state, frame);
    }

    /** Fecha episódios ainda abertos quando a sessão UDP é encerrada. */
    public void completeSession(long deviceId, long sessionId, Instant endedAt) {
        StreamKey key = new StreamKey(deviceId, sessionId);
        StreamState state = streams.get(key);
        if (state == null) return;
        synchronized (state) {
            state.closingAt = endedAt;
        }
        schedule(key, state);
    }

    /** Episódios confirmados que ainda estão ocorrendo; não são persistidos até terminar. */
    public List<SoundEventResponse> activeEventsForSession(long sessionId) {
        Instant now = Instant.now();
        return streams.entrySet().stream().filter(entry -> entry.getKey().sessionId() == sessionId)
                .flatMap(entry -> activeEvents(entry.getValue(), now).stream()).toList();
    }

    private List<SoundEventResponse> activeEvents(StreamState state, Instant now) {
        synchronized (state) {
            return state.active.values().stream().map(episode -> new SoundEventResponse(
                    -((state.sessionId * 1_000L) + episode.classIndex + 1),
                    "Possível " + episode.className + " em andamento na captura acústica.",
                    episode.group, episode.className, episode.startedAt, now,
                    Math.max(0, Duration.between(episode.startedAt, now).toMillis() / 1000.0),
                    episode.maxScore, "LIVE_UDP_ACTIVE", MODEL_VERSION)).toList();
        }
    }

    private boolean isEnabled() { return properties.isEnabled() && classifier.isAvailable(); }

    private void enqueue(StreamKey key, StreamState state, ClassificationFrame frame) {
        synchronized (state) {
            if (state.frames.size() == MAX_PENDING_FRAMES) {
                state.frames.removeFirst();
                logger.warn("Classificador em tempo real atrasado no dispositivo {}; descartando um quadro antigo.", key.deviceId());
            }
            state.frames.addLast(frame);
        }
        schedule(key, state);
    }

    private void schedule(StreamKey key, StreamState state) {
        synchronized (state) {
            if (state.processing || (state.frames.isEmpty() && state.closingAt == null)) return;
            state.processing = true;
        }
        try {
            executor.execute(() -> processOne(key, state));
        } catch (RejectedExecutionException exception) {
            synchronized (state) { state.processing = false; }
            logger.warn("Classificador em tempo real ocupado; o próximo quadro tentará novamente.");
        }
    }

    private void processOne(StreamKey key, StreamState state) {
        ClassificationFrame frame;
        Instant closingAt;
        synchronized (state) {
            frame = state.frames.pollFirst();
            closingAt = state.closingAt;
        }
        try {
            if (frame != null) processFrame(state, frame);
            if (frame == null && closingAt != null) finish(state, closingAt);
        } catch (RuntimeException exception) {
            logger.warn("Falha ao classificar a captura em tempo real do dispositivo {}: {}", key.deviceId(), exception.getMessage());
        } finally {
            boolean remove;
            synchronized (state) {
                state.processing = false;
                remove = state.closingAt != null && state.frames.isEmpty();
            }
            if (remove) {
                finish(state, state.closingAt);
                streams.remove(key, state);
            } else schedule(key, state);
        }
    }

    private void processFrame(StreamState state, ClassificationFrame frame) {
        float[][] scores = classifier.classify(frame.waveform());
        Map<Integer, SoundEventAnalysisService.ClassLabel> labels = classMap();
        // Uma janela curta normalmente gera um quadro; se houver mais, usa o último, que representa o áudio mais recente.
        float[] latestScores = scores[scores.length - 1];
        List<SoundEventAnalysisService.FrameSoundDetection> detections = analysisService.detectFrame(latestScores, labels);
        Map<Integer, SoundEventAnalysisService.FrameSoundDetection> byClass = new HashMap<>();
        detections.forEach(detection -> byClass.put(detection.classIndex(), detection));

        List<LiveEpisode> finished = new ArrayList<>();
        synchronized (state) {
            for (SoundEventAnalysisService.FrameSoundDetection detection : detections) {
                LiveEpisode active = state.active.get(detection.classIndex());
                if (active != null) {
                    active.extend(frame.endedAt(), detection.score());
                    continue;
                }
                PendingEpisode pending = state.pending.get(detection.classIndex());
                if (pending == null || frame.startedAt().isAfter(pending.lastSeenAt.plus(MAX_EPISODE_GAP))) {
                    state.pending.put(detection.classIndex(), new PendingEpisode(detection, frame.startedAt(), frame.endedAt()));
                } else if (pending.extend(frame.endedAt(), detection.score())) {
                    state.pending.remove(detection.classIndex());
                    state.active.put(detection.classIndex(), pending.activate());
                }
            }
            state.pending.entrySet().removeIf(entry -> !byClass.containsKey(entry.getKey())
                    && frame.startedAt().isAfter(entry.getValue().lastSeenAt.plus(MAX_EPISODE_GAP)));
            state.active.entrySet().removeIf(entry -> {
                if (byClass.containsKey(entry.getKey()) || !frame.startedAt().isAfter(entry.getValue().endedAt.plus(MAX_EPISODE_GAP))) return false;
                finished.add(entry.getValue());
                return true;
            });
        }
        // A escrita no banco não segura o monitor do fluxo UDP.
        persist(state, finished);
    }

    private void finish(StreamState state, Instant endedAt) {
        List<LiveEpisode> remaining;
        synchronized (state) {
            remaining = new ArrayList<>(state.active.values());
            state.active.clear();
            state.pending.clear();
        }
        persist(state, remaining);
    }

    private void persist(StreamState state, List<LiveEpisode> episodes) {
        if (episodes.isEmpty()) return;
        Establishment establishment = establishmentRepository.findById(state.establishmentId).orElse(null);
        if (establishment == null) return;
        List<SoundEvent> events = episodes.stream().map(episode -> new SoundEvent(establishment, state.sessionId, "LIVE_UDP",
                episode.classIndex, episode.classMid, episode.className, episode.group, episode.startedAt, episode.endedAt,
                episode.maxScore, episode.averageScore(), MODEL_VERSION, "VALID")).toList();
        eventRepository.saveAll(events);
    }

    private Map<Integer, SoundEventAnalysisService.ClassLabel> classMap() {
        Map<Integer, SoundEventAnalysisService.ClassLabel> cached = classMap;
        if (cached != null) return cached;
        synchronized (this) {
            if (classMap != null) return classMap;
            Map<Integer, SoundEventAnalysisService.ClassLabel> loaded = new HashMap<>();
            try (var lines = Files.lines(properties.getClassMapPath())) {
                lines.skip(1).forEach(line -> {
                    String[] parts = line.split(",", 3);
                    if (parts.length == 3) loaded.put(Integer.parseInt(parts[0]),
                            new SoundEventAnalysisService.ClassLabel(parts[1], unquote(parts[2])));
                });
            } catch (IOException exception) {
                throw new IllegalStateException("Não foi possível carregar o mapa de classes YAMNet.", exception);
            }
            if (loaded.size() != 521) throw new IllegalStateException("Mapa de classes YAMNet inválido.");
            classMap = Map.copyOf(loaded);
            return classMap;
        }
    }

    private static float[] downsample48kTo16k(byte[] pcm) {
        int samples = pcm.length / Short.BYTES;
        float[] downsampled = new float[samples / 3];
        for (int output = 0; output < downsampled.length; output++) {
            int input = output * 3 * Short.BYTES;
            short sample = (short) ((pcm[input] & 0xff) | (pcm[input + 1] << 8));
            downsampled[output] = sample / 32768.0f;
        }
        return downsampled;
    }

    private static String unquote(String value) {
        return value.startsWith("\"") && value.endsWith("\"") ? value.substring(1, value.length() - 1) : value;
    }

    private record StreamKey(long deviceId, long sessionId) { }
    private record ClassificationFrame(float[] waveform, Instant startedAt, Instant endedAt) { }

    private static final class StreamState {
        private final long establishmentId;
        private final long sessionId;
        private final float[] history = new float[WINDOW_SAMPLES];
        private final ArrayDeque<ClassificationFrame> frames = new ArrayDeque<>();
        private final Map<Integer, PendingEpisode> pending = new HashMap<>();
        private final Map<Integer, LiveEpisode> active = new HashMap<>();
        private int historySize;
        private int samplesSinceInference;
        private boolean processing;
        private Instant closingAt;

        private StreamState(long establishmentId, long sessionId) { this.establishmentId = establishmentId; this.sessionId = sessionId; }

        private synchronized ClassificationFrame append(float[] samples, Instant windowEndedAt) {
            if (samples.length >= WINDOW_SAMPLES) {
                System.arraycopy(samples, samples.length - WINDOW_SAMPLES, history, 0, WINDOW_SAMPLES);
                historySize = WINDOW_SAMPLES;
                samplesSinceInference = HOP_SAMPLES;
            } else {
                int overflow = Math.max(0, historySize + samples.length - WINDOW_SAMPLES);
                if (overflow > 0) System.arraycopy(history, overflow, history, 0, historySize - overflow);
                historySize -= overflow;
                System.arraycopy(samples, 0, history, historySize, samples.length);
                historySize += samples.length;
                samplesSinceInference += samples.length;
            }
            if (historySize < WINDOW_SAMPLES || samplesSinceInference < HOP_SAMPLES) return null;
            samplesSinceInference -= HOP_SAMPLES;
            return new ClassificationFrame(history.clone(), windowEndedAt.minus(WINDOW_DURATION), windowEndedAt);
        }
    }

    private static final class PendingEpisode {
        private final String group; private final int classIndex; private final String classMid; private final String className;
        private final Instant startedAt; private Instant lastSeenAt; private Instant endedAt; private double maxScore; private double scoreSum; private int samples = 1;
        private PendingEpisode(SoundEventAnalysisService.FrameSoundDetection detection, Instant startedAt, Instant endedAt) {
            group = detection.group(); classIndex = detection.classIndex(); classMid = detection.classMid(); className = detection.className();
            this.startedAt = startedAt; lastSeenAt = startedAt; this.endedAt = endedAt; maxScore = detection.score(); scoreSum = detection.score();
        }
        private boolean extend(Instant endedAt, double score) { lastSeenAt = endedAt.minus(WINDOW_DURATION); this.endedAt = endedAt; maxScore = Math.max(maxScore, score); scoreSum += score; return ++samples >= 2; }
        private LiveEpisode activate() { return new LiveEpisode(group, classIndex, classMid, className, startedAt, endedAt, maxScore, scoreSum, samples); }
    }

    private static final class LiveEpisode {
        private final String group; private final int classIndex; private final String classMid; private final String className; private final Instant startedAt;
        private Instant endedAt; private double maxScore; private double scoreSum; private int samples;
        private LiveEpisode(String group, int classIndex, String classMid, String className, Instant startedAt, Instant endedAt, double maxScore, double scoreSum, int samples) {
            this.group = group; this.classIndex = classIndex; this.classMid = classMid; this.className = className; this.startedAt = startedAt;
            this.endedAt = endedAt; this.maxScore = maxScore; this.scoreSum = scoreSum; this.samples = samples;
        }
        private void extend(Instant endedAt, double score) { this.endedAt = endedAt; maxScore = Math.max(maxScore, score); scoreSum += score; samples++; }
        private double averageScore() { return scoreSum / samples; }
    }
}
