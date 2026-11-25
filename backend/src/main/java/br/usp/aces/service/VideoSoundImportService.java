package br.usp.aces.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

import br.usp.aces.config.YamnetProperties;
import br.usp.aces.dto.SoundEventResponse;
import br.usp.aces.model.Establishment;
import br.usp.aces.model.Device;
import br.usp.aces.model.DeviceStatus;
import br.usp.aces.model.MeasurementQuality;
import br.usp.aces.model.SoundEvent;
import br.usp.aces.repository.EstablishmentRepository;
import br.usp.aces.repository.DeviceRepository;
import br.usp.aces.repository.SoundEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Importador temporário de vídeo para validar o classificador sem a captura física. */
@Service
public class VideoSoundImportService {
    private static final Logger logger = LoggerFactory.getLogger(VideoSoundImportService.class);
    private static final String MODEL_VERSION = "yamnet-onnx-audiomagic-f25b741";
    private static final int SAMPLE_RATE = 48_000;
    private static final int CHANNELS = 2;
    private static final Duration MAX_EPISODE_GAP = Duration.ofSeconds(2);
    private final YamnetProperties properties;
    private final YamnetOnnxClassifier classifier;
    private final SoundEventAnalysisService analysisService;
    private final SoundEventRepository eventRepository;
    private final EstablishmentRepository establishmentRepository;
    private final DeviceRepository deviceRepository;
    private final DeviceCodeService deviceCodeService;
    private final MeasurementIngestionService measurementIngestionService;
    private final SimulationEnvironmentService simulationEnvironmentService;
    private final Executor executor;
    private EfficientAtSoundService efficientAt;

    @org.springframework.beans.factory.annotation.Autowired
    void setEfficientAt(EfficientAtSoundService efficientAt) { this.efficientAt = efficientAt; }

    public VideoSoundImportService(YamnetProperties properties, YamnetOnnxClassifier classifier,
            SoundEventAnalysisService analysisService, SoundEventRepository eventRepository,
            EstablishmentRepository establishmentRepository, DeviceRepository deviceRepository, DeviceCodeService deviceCodeService,
            MeasurementIngestionService measurementIngestionService, SimulationEnvironmentService simulationEnvironmentService,
            @Qualifier("soundClassifierExecutor") Executor executor) {
        this.properties = properties; this.classifier = classifier; this.analysisService = analysisService;
        this.eventRepository = eventRepository; this.establishmentRepository = establishmentRepository; this.deviceRepository = deviceRepository;
        this.deviceCodeService = deviceCodeService; this.measurementIngestionService = measurementIngestionService;
        this.simulationEnvironmentService = simulationEnvironmentService; this.executor = executor;
    }

    public long submit(Path temporaryVideo) {
        Establishment establishment = simulationEnvironmentService.environment();
        long establishmentId = establishment.getId();
        Device simulatedDevice = deviceRepository.findFirstByEstablishmentIdAndHardwareVersion(establishmentId, "Vídeo simulado")
                .orElseGet(() -> deviceRepository.save(new Device(establishment, "Vídeo simulado", "Vídeo simulado", DeviceStatus.ACTIVE,
                        deviceCodeService.generateAvailableCode())));
        long sessionId = measurementIngestionService.createSession(simulatedDevice.getId(), Instant.now()).sessionId();
        try {
            executor.execute(() -> analyze(establishmentId, sessionId, temporaryVideo));
        } catch (RejectedExecutionException exception) {
            deleteQuietly(temporaryVideo);
            measurementIngestionService.completeSession(sessionId, Instant.now());
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Há análises de vídeo em andamento. Aguarde para enviar outro vídeo.");
        }
        return sessionId;
    }

    public List<SoundEventResponse> listForAdmin() {
        return mergeForDisplay(eventRepository.findByEstablishmentIdOrderByStartedAtDesc(simulationEnvironmentService.environment().getId()));
    }

    public List<SoundEventResponse> listForAdminSession(long sessionId) {
        return mergeForDisplay(eventRepository.findByMeasurementSessionIdOrderByStartedAtDesc(sessionId));
    }

    public List<SoundEventResponse> listForAdminPeriod(long establishmentId, Instant from, Instant to) {
        if (!to.isAfter(from) || Duration.between(from, to).compareTo(Duration.ofDays(31)) > 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Período de eventos inválido.");
        if (!establishmentRepository.existsById(establishmentId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Local não encontrado.");
        return mergeForDisplay(eventRepository.findByEstablishmentIdAndStartedAtLessThanAndEndedAtGreaterThanOrderByStartedAtAsc(establishmentId, to, from));
    }

    public long simulationEnvironmentId() { return simulationEnvironmentService.environment().getId(); }

    private void analyze(long establishmentId, long sessionId, Path temporaryVideo) {
        try {
            byte[] pcmStereo48k = extractPcm(temporaryVideo);
            byte[] pcmMono48k = AudioClassifierPipeline.stereo48kToMonoPcm(pcmStereo48k);
            Instant captureStart = Instant.now();
            ingestSimulatedWindows(sessionId, pcmMono48k, captureStart);
            Instant importedAt = captureStart;
            Establishment establishment = establishmentRepository.findById(establishmentId)
                    .orElseThrow(() -> new IllegalArgumentException("Local não encontrado durante a análise."));
            eventRepository.deleteByEstablishmentIdAndSource(establishmentId, "VIDEO_IMPORT");
            List<SoundEvent> events = List.of();
            if (classifier.isAvailable()) {
              try {
                float[] mono16k = AudioClassifierPipeline.stereo48kToMono16k(pcmStereo48k);
                float[][] scores = classifier.classify(mono16k);
                Map<Integer, SoundEventAnalysisService.ClassLabel> labels = loadClassMap();
                events = analysisService.aggregate(scores, labels, importedAt).stream()
                        .map(event -> new SoundEvent(establishment, sessionId, "VIDEO_IMPORT", event.classIndex(), event.classMid(), event.className(),
                                event.group(), event.startedAt(), event.endedAt(), event.maxScore(), event.averageScore(), MODEL_VERSION, "VALID"))
                        .toList();
                eventRepository.saveAll(events);
              } catch (RuntimeException | IOException ex) {
                logger.error("Falha YAMNet na análise do vídeo simulado", ex);
              }
            }
            if (efficientAt != null) {
                try { efficientAt.analyzeVideo(establishmentId, sessionId, pcmMono48k, captureStart); }
                catch (RuntimeException ex) { logger.error("Falha EfficientAT na análise do vídeo simulado", ex); }
            }
            measurementIngestionService.completeSession(sessionId, captureStart.plusMillis(Math.round(pcmMono48k.length / 96.0)));
            logger.info("Vídeo de teste analisado para o local {}: {} evento(s) classificados.", establishmentId, events.size());
        } catch (Exception exception) {
            logger.error("Falha na análise YAMNet do vídeo de teste para o local {}.", establishmentId, exception);
            try { measurementIngestionService.completeSession(sessionId, Instant.now()); } catch (Exception ignored) { }
        } finally {
            deleteQuietly(temporaryVideo);
        }
    }

    private void ingestSimulatedWindows(long sessionId, byte[] monoPcm, Instant start) {
        int bytesPerSecond = SAMPLE_RATE * Short.BYTES;
        long sequence = 1;
        for (int offset = 0; offset < monoPcm.length; offset += bytesPerSecond) {
            int length = Math.min(bytesPerSecond, monoPcm.length - offset);
            byte[] window = java.util.Arrays.copyOfRange(monoPcm, offset, offset + length);
            measurementIngestionService.ingestPcmWindow(sessionId, sequence++, start.plusMillis(offset / 96), window,
                    MeasurementQuality.SYNTHETIC, false, true);
        }
    }

    private byte[] extractPcm(Path video) throws IOException, InterruptedException {
        long maxBytes = (long) properties.getMaxVideoSeconds() * SAMPLE_RATE * CHANNELS * Short.BYTES;
        Process process = new ProcessBuilder(properties.getFfmpegBinary(), "-v", "error", "-i", video.toString(), "-t",
                String.valueOf(properties.getMaxVideoSeconds()), "-vn", "-ac", "2", "-ar", "48000", "-f", "s16le", "pipe:1")
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        byte[] pcm;
        try (InputStream stdout = process.getInputStream()) { pcm = stdout.readNBytes(Math.toIntExact(maxBytes + 1)); }
        if (!process.waitFor(30, java.util.concurrent.TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IOException("A extração de áudio excedeu o tempo permitido.");
        }
        if (process.exitValue() != 0 || pcm.length == 0) throw new IOException("O vídeo não possui áudio compatível para análise.");
        if (pcm.length > maxBytes) throw new IOException("O vídeo excede o limite de duração para análise.");
        return pcm;
    }

    private Map<Integer, SoundEventAnalysisService.ClassLabel> loadClassMap() throws IOException {
        Map<Integer, SoundEventAnalysisService.ClassLabel> labels = new HashMap<>();
        try (var lines = Files.lines(properties.getClassMapPath())) {
            lines.skip(1).forEach(line -> {
                String[] parts = line.split(",", 3);
                if (parts.length == 3) labels.put(Integer.parseInt(parts[0]), new SoundEventAnalysisService.ClassLabel(parts[1], unquote(parts[2])));
            });
        }
        if (labels.size() != 521) throw new IOException("Mapa de classes YAMNet inválido: " + labels.size() + " entradas.");
        return labels;
    }

    private SoundEventResponse toResponse(SoundEvent event) {
        double duration = Duration.between(event.getStartedAt(), event.getEndedAt()).toMillis() / 1000.0;
        String description = eventDescription(event.getClassName(), event.getSource());
        return new SoundEventResponse(event.getId(), description, event.getDisplayGroup(), event.getClassName(), event.getStartedAt(),
                event.getEndedAt(), duration, event.getMaxScore(), event.getSource(), event.getModelVersion());
    }

    /** Também consolida eventos persistidos antes desta regra, para não repetir notificações na interface. */
    private List<SoundEventResponse> mergeForDisplay(List<SoundEvent> events) {
        List<SoundEvent> ordered = events.stream().sorted(java.util.Comparator.comparing(SoundEvent::getModelVersion)
                .thenComparing(SoundEvent::getSource).thenComparingInt(SoundEvent::getClassIndex)
                .thenComparing(SoundEvent::getStartedAt)).toList();
        List<MergedStoredEvent> merged = new java.util.ArrayList<>();
        for (SoundEvent event : ordered) {
            if (merged.isEmpty()) { merged.add(MergedStoredEvent.from(event)); continue; }
            MergedStoredEvent previous = merged.getLast();
            if (previous.classIndex == event.getClassIndex() && previous.source.equals(event.getSource())
                    && java.util.Objects.equals(previous.modelVersion, event.getModelVersion())
                    && !event.getStartedAt().isAfter(previous.endedAt.plus(MAX_EPISODE_GAP))) previous.extend(event);
            else merged.add(MergedStoredEvent.from(event));
        }
        return merged.stream().sorted(java.util.Comparator.comparing((MergedStoredEvent event) -> event.startedAt).reversed())
                .map(MergedStoredEvent::toResponse).toList();
    }

    private static final class MergedStoredEvent {
        private final long id; private final int classIndex; private final String displayGroup; private final String className;
        private final String source; private final String modelVersion; private Instant startedAt; private Instant endedAt; private double maxScore;
        private MergedStoredEvent(SoundEvent event) { id = event.getId(); classIndex = event.getClassIndex(); displayGroup = event.getDisplayGroup(); className = event.getClassName(); source = event.getSource(); modelVersion = event.getModelVersion(); startedAt = event.getStartedAt(); endedAt = event.getEndedAt(); maxScore = event.getMaxScore(); }
        private static MergedStoredEvent from(SoundEvent event) { return new MergedStoredEvent(event); }
        private void extend(SoundEvent event) { endedAt = event.getEndedAt().isAfter(endedAt) ? event.getEndedAt() : endedAt; maxScore = Math.max(maxScore, event.getMaxScore()); }
        private SoundEventResponse toResponse() { double duration = Duration.between(startedAt, endedAt).toMillis() / 1000.0; return new SoundEventResponse(id, eventDescription(className, source), displayGroup, className, startedAt, endedAt, duration, maxScore, source, modelVersion); }
    }

    private static String eventDescription(String className, String source) {
        return "Possível " + className + ("VIDEO_IMPORT".equals(source)
                ? " detectado durante um vídeo de teste."
                : " detectado durante a captura acústica.");
    }

    private static String unquote(String value) { return value.startsWith("\"") && value.endsWith("\"") ? value.substring(1, value.length() - 1) : value; }
    private static void deleteQuietly(Path path) { try { Files.deleteIfExists(path); } catch (IOException ignored) { } }
}
