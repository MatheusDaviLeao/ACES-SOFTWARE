package br.usp.aces.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import br.usp.aces.dto.ActivityPeriodResponse;
import br.usp.aces.dto.IngestPcmWindowRequest;
import br.usp.aces.dto.FrequencyBandEnergyResponse;
import br.usp.aces.dto.MeasurementWindowResponse;
import br.usp.aces.dto.SessionAnalysisResponse;
import br.usp.aces.dto.SessionMeasurementsResponse;
import br.usp.aces.dto.TonalComponentResponse;
import br.usp.aces.dsp.AcousticMetrics;
import br.usp.aces.dsp.AcousticProcessingService;
import br.usp.aces.dsp.FrequencyBandEnergy;
import br.usp.aces.dsp.Pcm16LittleEndianDecoder;
import br.usp.aces.dsp.PcmFormat;
import br.usp.aces.dsp.SpectrumAnalysis;
import br.usp.aces.dsp.SpectrumAnalyzer;
import br.usp.aces.model.AcousticWindow;
import br.usp.aces.model.Device;
import br.usp.aces.model.MeasurementQuality;
import br.usp.aces.model.MeasurementSession;
import br.usp.aces.model.MeasurementSessionStatus;
import br.usp.aces.repository.AcousticWindowRepository;
import br.usp.aces.repository.DeviceRepository;
import br.usp.aces.repository.MeasurementSessionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Pipeline de dados de produção: recebe uma janela PCM, calcula os indicadores e persiste apenas
 * os resultados necessários aos dashboards. O PCM bruto não é mantido neste MVP.
 */
@Service
public class MeasurementIngestionService {
    private static final int MAX_PCM_BYTES = 2_000_000;
    private static final double ABRUPT_EVENT_CREST_FACTOR_DB = 8.0;
    private static final int MIN_TONAL_WINDOWS = 3;
    private static final double TONAL_FREQUENCY_TOLERANCE_HZ = 25.0;
    private static final double MIN_TONAL_PEAK_MAGNITUDE = 0.03;
    private static final int MAX_TONAL_PEAKS_PER_WINDOW = 5;

    private final DeviceRepository deviceRepository;
    private final MeasurementSessionRepository sessionRepository;
    private final AcousticWindowRepository windowRepository;
    private final AcousticMinuteSummaryService minuteSummaryService;
    private final AcousticProcessingService processingService = new AcousticProcessingService();
    private final SpectrumAnalyzer spectrumAnalyzer = new SpectrumAnalyzer();
    private final Pcm16LittleEndianDecoder pcmDecoder = new Pcm16LittleEndianDecoder();

    public MeasurementIngestionService(DeviceRepository deviceRepository, MeasurementSessionRepository sessionRepository,
            AcousticWindowRepository windowRepository, AcousticMinuteSummaryService minuteSummaryService) {
        this.deviceRepository = deviceRepository;
        this.sessionRepository = sessionRepository;
        this.windowRepository = windowRepository;
        this.minuteSummaryService = minuteSummaryService;
    }

    @Transactional
    public SessionMeasurementsResponse createSession(long deviceId, Instant startedAt) {
        Device device = deviceRepository.findById(deviceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dispositivo não encontrado."));
        Instant sessionStart = startedAt == null ? Instant.now() : startedAt;
        device.recordMeasurementAt(sessionStart);
        MeasurementSession session = sessionRepository.save(new MeasurementSession(
                device, sessionStart, PcmFormat.PCM_SIGNED_16_LE_MONO_48_KHZ.sampleRateHz(),
                PcmFormat.PCM_SIGNED_16_LE_MONO_48_KHZ.bitsPerSample(), PcmFormat.PCM_SIGNED_16_LE_MONO_48_KHZ.channels()));
        return toSessionResponse(session, List.of());
    }

    /**
     * Recupera sessões deixadas ativas por uma interrupção do processo de aquisição.
     * Há apenas um fluxo UDP por dispositivo na primeira versão do protocolo ACES2.
     */
    @Transactional
    public int completeActiveSessionsForDevice(long deviceId, Instant endedAt) {
        Instant completionTime = endedAt == null ? Instant.now() : endedAt;
        List<MeasurementSession> activeSessions = sessionRepository.findByDeviceIdAndStatus(deviceId,
                MeasurementSessionStatus.ACTIVE);
        activeSessions.forEach(session -> session.complete(completionTime));
        return activeSessions.size();
    }

    @Transactional
    public MeasurementWindowResponse ingestWindow(long sessionId, IngestPcmWindowRequest request) {
        return toWindowResponse(ingestPcmWindow(sessionId, request.sequence(), request.capturedAt(), decodeBase64(request.pcmBase64()),
                MeasurementQuality.VALID, false, false));
    }

    @Transactional
    public AcousticWindow ingestPcmWindow(long sessionId, long sequence, Instant capturedAt, byte[] payload,
            MeasurementQuality quality, boolean calibrated, boolean synthetic) {
        MeasurementSession session = requireActiveSession(sessionId);
        long expectedSequence = windowRepository.findFirstBySessionIdOrderBySequenceDesc(sessionId)
                .map(window -> window.getSequence() + 1)
                .orElse(1L);
        if (sequence != expectedSequence) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Sequência inválida: esperada " + expectedSequence + ", recebida " + sequence + ".");
        }
        if (payload.length > MAX_PCM_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "A janela PCM excede o limite de 2 MB.");
        }

        PcmFormat format = PcmFormat.PCM_SIGNED_16_LE_MONO_48_KHZ;
        double[] samples;
        try {
            samples = pcmDecoder.decode(payload, format);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
        AcousticMetrics metrics = processingService.analyze(samples, format.sampleRateHz());
        SpectrumAnalysis spectrum = spectrumAnalyzer.analyze(samples, format.sampleRateHz());
        List<TonalPeak> tonalPeaks = findTonalPeaks(spectrum);
        AcousticWindow window = windowRepository.save(new AcousticWindow(
                session, sequence, capturedAt, metrics.durationMs(), metrics.sampleCount(), metrics.rms(), metrics.rmsDbfs(),
                metrics.peak(), metrics.peakDbfs(), bandPower(spectrum, "low"), bandPower(spectrum, "mid"),
                bandPower(spectrum, "high"), bandPower(spectrum, "very-high"), spectrum.dominantFrequencyHz(),
                isAbruptEvent(metrics), serializeTonalPeaks(tonalPeaks), serializeTonalPeakData(tonalPeaks), quality, calibrated, synthetic));
        minuteSummaryService.record(window);
        return window;
    }

    @Transactional
    public SessionMeasurementsResponse completeSession(long sessionId, Instant endedAt) {
        MeasurementSession session = requireActiveSession(sessionId);
        session.complete(endedAt == null ? Instant.now() : endedAt);
        return toSessionResponse(session, windowRepository.findBySessionIdOrderBySequenceAsc(sessionId));
    }

    @Transactional(readOnly = true)
    public SessionMeasurementsResponse getSessionMeasurements(long sessionId) {
        return getSessionMeasurements(sessionId, null);
    }

    /**
     * Retorna as janelas a partir do instante informado. O recorte permite acompanhar fluxos
     * contínuos em tempo real sem transferir toda a sessão a cada atualização do dashboard.
     */
    @Transactional(readOnly = true)
    public SessionMeasurementsResponse getSessionMeasurements(long sessionId, Instant capturedAfter) {
        MeasurementSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sessão não encontrada."));
        List<AcousticWindow> windows = capturedAfter == null
                ? windowRepository.findBySessionIdOrderBySequenceAsc(sessionId)
                : windowRepository.findBySessionIdAndCapturedAtGreaterThanEqualOrderBySequenceAsc(sessionId, capturedAfter);
        return toSessionResponse(session, windows);
    }

    private MeasurementSession requireActiveSession(long sessionId) {
        MeasurementSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sessão não encontrada."));
        if (session.getStatus() != MeasurementSessionStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A sessão não está ativa para receber PCM.");
        }
        return session;
    }

    private byte[] decodeBase64(String encodedPayload) {
        try {
            return Base64.getDecoder().decode(encodedPayload);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "pcmBase64 deve conter Base64 válido.", exception);
        }
    }

    private boolean isAbruptEvent(AcousticMetrics metrics) {
        return metrics.rmsDbfs() != null && metrics.peakDbfs() != null
                && metrics.peakDbfs() - metrics.rmsDbfs() >= ABRUPT_EVENT_CREST_FACTOR_DB;
    }

    private double bandPower(SpectrumAnalysis spectrum, String name) {
        return spectrum.bands().stream().filter(band -> band.name().equals(name)).findFirst()
                .map(FrequencyBandEnergy::power)
                .orElseThrow(() -> new IllegalStateException("Banda ausente: " + name));
    }

    private SessionMeasurementsResponse toSessionResponse(MeasurementSession session, List<AcousticWindow> windows) {
        List<MeasurementWindowResponse> measurements = windows.stream().map(this::toWindowResponse).toList();
        return new SessionMeasurementsResponse(
                session.getDevice().getEstablishment().getId(), session.getDevice().getId(), session.getId(), session.getStatus(),
                session.getSampleRateHz(), measurements, analyzeSession(windows));
    }

    private MeasurementWindowResponse toWindowResponse(AcousticWindow window) {
        return new MeasurementWindowResponse(
                window.getSequence(), window.getCapturedAt(), window.getDurationMs(), window.getSampleCount(), window.getRms(),
                window.getRmsDbfs(), window.getPeak(), window.getPeakDbfs(), List.of(
                        new FrequencyBandEnergyResponse("low", 20, 250, window.getLowBandPower()),
                        new FrequencyBandEnergyResponse("mid", 250, 2_000, window.getMidBandPower()),
                        new FrequencyBandEnergyResponse("high", 2_000, 8_000, window.getHighBandPower()),
                        new FrequencyBandEnergyResponse("very-high", 8_000, 20_000, window.getVeryHighBandPower())),
                window.getDominantFrequencyHz(), window.isAbruptEvent(), parseTonalPeaks(window.getTonalPeakFrequenciesHz()),
                window.getQuality(), window.isCalibrated(), window.isSynthetic());
    }

    private SessionAnalysisResponse analyzeSession(List<AcousticWindow> windows) {
        List<Double> rmsDbfs = windows.stream().map(AcousticWindow::getRmsDbfs).filter(value -> value != null).toList();
        Double variation = rmsDbfs.size() < 2 ? null : percentile(rmsDbfs, 0.9) - percentile(rmsDbfs, 0.1);
        int eventCount = (int) windows.stream().filter(AcousticWindow::isAbruptEvent).count();
        List<TonalComponentResponse> tones = findPersistentTones(windows);
        TonalComponentResponse dominantTone = tones.stream().filter(tone -> tone.energyScore() > 0.0)
                .max(Comparator.comparingDouble(TonalComponentResponse::energyScore))
                .orElse(null);
        return new SessionAnalysisResponse(variation, eventCount, tones, dominantTone, summarizeActivityPeriods(windows));
    }

    private List<TonalComponentResponse> findPersistentTones(List<AcousticWindow> windows) {
        List<TonalGroup> groups = new ArrayList<>();
        for (AcousticWindow window : windows) {
            for (TonalPeak peak : parseTonalPeakData(window)) {
                TonalGroup group = findContinuingTone(groups, window, peak.frequencyHz());
                if (group == null) {
                    groups.add(new TonalGroup(peak, window));
                } else {
                    group.add(peak, window);
                }
            }
        }
        return groups.stream().filter(TonalGroup::isPersistent).map(TonalGroup::toResponse).toList();
    }

    private TonalGroup findContinuingTone(List<TonalGroup> groups, AcousticWindow window, double frequencyHz) {
        return groups.stream().filter(group -> group.continuesWith(window, frequencyHz))
                .min(Comparator.comparingDouble(group -> Math.abs(group.averageFrequencyHz() - frequencyHz)))
                .orElse(null);
    }

    private List<TonalPeak> findTonalPeaks(SpectrumAnalysis spectrum) {
        List<Integer> peakBins = new ArrayList<>();
        double[] magnitudes = spectrum.magnitudes();
        for (int bin = 1; bin < magnitudes.length - 1; bin++) {
            if (spectrum.frequenciesHz()[bin] >= 20.0 && magnitudes[bin] >= MIN_TONAL_PEAK_MAGNITUDE
                    && magnitudes[bin] >= magnitudes[bin - 1] && magnitudes[bin] > magnitudes[bin + 1]) {
                peakBins.add(bin);
            }
        }
        return peakBins.stream().sorted(Comparator.comparingDouble((Integer bin) -> magnitudes[bin]).reversed())
                .limit(MAX_TONAL_PEAKS_PER_WINDOW)
                .map(bin -> new TonalPeak(spectrum.frequenciesHz()[bin], magnitudes[bin])).toList();
    }

    private String serializeTonalPeaks(List<TonalPeak> peaks) {
        return peaks.stream().map(peak -> String.format(Locale.ROOT, "%.3f", peak.frequencyHz()))
                .reduce((first, second) -> first + "," + second).orElse("");
    }

    private String serializeTonalPeakData(List<TonalPeak> peaks) {
        return peaks.stream().map(peak -> String.format(Locale.ROOT, "%.3f:%.9f", peak.frequencyHz(), peak.magnitude()))
                .reduce((first, second) -> first + ";" + second).orElse("");
    }

    private List<Double> parseTonalPeaks(String serializedFrequenciesHz) {
        if (serializedFrequenciesHz == null || serializedFrequenciesHz.isBlank()) return List.of();
        try {
            return Arrays.stream(serializedFrequenciesHz.split(",")).map(Double::parseDouble).toList();
        } catch (NumberFormatException exception) {
            return List.of();
        }
    }

    private List<TonalPeak> parseTonalPeakData(AcousticWindow window) {
        String serialized = window.getTonalPeakData();
        if (serialized == null || serialized.isBlank()) {
            return parseTonalPeaks(window.getTonalPeakFrequenciesHz()).stream().map(frequency -> new TonalPeak(frequency, 0.0)).toList();
        }
        try {
            return Arrays.stream(serialized.split(";")).map(item -> item.split(":", 2))
                    .filter(parts -> parts.length == 2)
                    .map(parts -> new TonalPeak(Double.parseDouble(parts[0]), Double.parseDouble(parts[1]))).toList();
        } catch (NumberFormatException exception) {
            return List.of();
        }
    }

    private List<ActivityPeriodResponse> summarizeActivityPeriods(List<AcousticWindow> windows) {
        Map<Instant, List<AcousticWindow>> byMinute = new LinkedHashMap<>();
        for (AcousticWindow window : windows) {
            byMinute.computeIfAbsent(window.getCapturedAt().truncatedTo(ChronoUnit.MINUTES), ignored -> new ArrayList<>()).add(window);
        }
        return byMinute.entrySet().stream().map(entry -> {
            List<AcousticWindow> bucket = entry.getValue();
            Double average = bucket.stream().map(AcousticWindow::getRmsDbfs).filter(value -> value != null)
                    .mapToDouble(Double::doubleValue).average().stream().boxed().findFirst().orElse(null);
            int events = (int) bucket.stream().filter(AcousticWindow::isAbruptEvent).count();
            Instant endedAt = bucket.stream().max(Comparator.comparing(AcousticWindow::getCapturedAt)).orElseThrow().getCapturedAt()
                    .plusMillis(Math.round(bucket.getLast().getDurationMs()));
            return new ActivityPeriodResponse(entry.getKey(), endedAt, average, events);
        }).toList();
    }

    private double percentile(List<Double> values, double percentile) {
        List<Double> sorted = values.stream().sorted().toList();
        double position = (sorted.size() - 1) * percentile;
        int lower = (int) Math.floor(position);
        int upper = (int) Math.ceil(position);
        return sorted.get(lower) + (sorted.get(upper) - sorted.get(lower)) * (position - lower);
    }

    private static final class TonalGroup {
        private double frequencyTotal;
        private double energyScore;
        private int windowCount;
        private final AcousticWindow firstWindow;
        private AcousticWindow lastWindow;

        private TonalGroup(TonalPeak peak, AcousticWindow window) {
            this.frequencyTotal = peak.frequencyHz();
            this.energyScore = peak.magnitude() * peak.magnitude();
            this.windowCount = 1;
            this.firstWindow = window;
            this.lastWindow = window;
        }

        private boolean continuesWith(AcousticWindow window, double frequencyHz) {
            return window.getSequence() == lastWindow.getSequence() + 1
                    && Math.abs(averageFrequencyHz() - frequencyHz) <= TONAL_FREQUENCY_TOLERANCE_HZ;
        }

        private void add(TonalPeak peak, AcousticWindow window) {
            frequencyTotal += peak.frequencyHz();
            energyScore += peak.magnitude() * peak.magnitude();
            windowCount++;
            lastWindow = window;
        }

        private double averageFrequencyHz() { return frequencyTotal / windowCount; }
        private boolean isPersistent() { return windowCount >= MIN_TONAL_WINDOWS; }

        private TonalComponentResponse toResponse() {
            return new TonalComponentResponse(averageFrequencyHz(), firstWindow.getCapturedAt(),
                    lastWindow.getCapturedAt().plusMillis(Math.round(lastWindow.getDurationMs())), windowCount, energyScore);
        }
    }

    private record TonalPeak(double frequencyHz, double magnitude) { }
}
