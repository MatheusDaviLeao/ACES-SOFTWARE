package br.usp.aces.service;

import java.time.Instant;

import br.usp.aces.dto.DemoSessionRequest;
import br.usp.aces.dto.SessionMeasurementsResponse;
import br.usp.aces.dsp.Pcm16LittleEndianEncoder;
import br.usp.aces.model.Device;
import br.usp.aces.model.DeviceStatus;
import br.usp.aces.model.Establishment;
import br.usp.aces.model.MeasurementQuality;
import br.usp.aces.repository.DeviceRepository;
import br.usp.aces.repository.EstablishmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Produz PCM sintético parametrizável, sempre passando pela mesma pipeline de ingestão. */
@Service
public class DemoMeasurementService {
    private static final String DEMO_ESTABLISHMENT_NAME = "ACES — Fonte sintética";
    private static final int SAMPLE_RATE_HZ = 48_000;
    private static final double MAX_SYNTHETIC_SIGNAL_AMPLITUDE = 0.95;

    private final EstablishmentRepository establishmentRepository;
    private final DeviceRepository deviceRepository;
    private final DeviceCodeService deviceCodeService;
    private final MeasurementIngestionService ingestionService;
    private final Pcm16LittleEndianEncoder pcmEncoder = new Pcm16LittleEndianEncoder();

    public DemoMeasurementService(EstablishmentRepository establishmentRepository, DeviceRepository deviceRepository,
            MeasurementIngestionService ingestionService, DeviceCodeService deviceCodeService) {
        this.establishmentRepository = establishmentRepository;
        this.deviceRepository = deviceRepository;
        this.ingestionService = ingestionService;
        this.deviceCodeService = deviceCodeService;
    }

    @Transactional
    public SessionMeasurementsResponse createDemoSession(DemoSessionRequest request) {
        DemoConfiguration config = DemoConfiguration.from(request);
        Device device = getOrCreateDemoDevice();
        Instant startedAt = Instant.now();
        long sessionId = ingestionService.createSession(device.getId(), startedAt).sessionId();
        int windowCount = (int) Math.ceil(config.durationMs / (double) config.windowDurationMs);

        for (int windowIndex = 0; windowIndex < windowCount; windowIndex++) {
            int currentDurationMs = Math.min(config.windowDurationMs, config.durationMs - windowIndex * config.windowDurationMs);
            int sampleCount = (int) Math.round(SAMPLE_RATE_HZ * currentDurationMs / 1_000.0);
            double[] samples = generateWindow(config, windowIndex, windowCount, sampleCount);
            Instant capturedAt = startedAt.plusMillis((long) windowIndex * config.windowDurationMs);
            ingestionService.ingestPcmWindow(sessionId, windowIndex + 1L, capturedAt, pcmEncoder.encode(samples),
                    MeasurementQuality.SYNTHETIC, false, true);
        }
        return ingestionService.completeSession(sessionId, startedAt.plusMillis(config.durationMs));
    }

    public SessionMeasurementsResponse createDemoSession() {
        return createDemoSession(null);
    }

    /** Mantido para compatibilidade com a demonstração e testes anteriores. */
    public SessionMeasurementsResponse getSessionMeasurements(long sessionId) {
        return ingestionService.getSessionMeasurements(sessionId);
    }

    private Device getOrCreateDemoDevice() {
        Establishment establishment = establishmentRepository.findFirstByName(DEMO_ESTABLISHMENT_NAME)
                .orElseGet(() -> establishmentRepository.save(new Establishment(DEMO_ESTABLISHMENT_NAME)));
        return deviceRepository.findFirstByEstablishmentIdOrderByIdAsc(establishment.getId())
                .orElseGet(() -> deviceRepository.save(new Device(establishment, "Simulador", "simulator-2.0", DeviceStatus.ACTIVE,
                        deviceCodeService.generateAvailableCode())));
    }

    private double[] generateWindow(DemoConfiguration config, int windowIndex, int windowCount, int sampleCount) {
        double phase = windowCount == 1 ? 0.0 : 2.0 * Math.PI * windowIndex / (windowCount - 1.0);
        double frequencyHz = config.baseFrequencyHz + config.frequencyVariationHz * Math.sin(phase);
        double amplitude = config.amplitude * (1.0 + config.amplitudeVariation * Math.sin(phase));
        double[] samples = new double[sampleCount];
        for (int index = 0; index < sampleCount; index++) {
            double instant = index / (double) SAMPLE_RATE_HZ;
            double value = amplitude * Math.sin(2.0 * Math.PI * frequencyHz * instant)
                    + config.tonalAmplitude * Math.sin(2.0 * Math.PI * config.tonalFrequencyHz * instant);
            samples[index] = value;
        }
        if (config.abruptEventEveryWindows > 0 && (windowIndex + 1) % config.abruptEventEveryWindows == 0) {
            samples[sampleCount / 2] = 32767.0 / 32768.0;
        }
        return samples;
    }

    private record DemoConfiguration(double baseFrequencyHz, double amplitude, int durationMs, int windowDurationMs,
            double frequencyVariationHz, double amplitudeVariation, int abruptEventEveryWindows, double tonalFrequencyHz,
            double tonalAmplitude) {
        private static DemoConfiguration from(DemoSessionRequest request) {
            double baseFrequencyHz = value(request == null ? null : request.baseFrequencyHz(), 1_000.0);
            double amplitude = value(request == null ? null : request.amplitude(), 0.5);
            int durationMs = value(request == null ? null : request.durationMs(), 15_000);
            int windowDurationMs = value(request == null ? null : request.windowDurationMs(), 100);
            double frequencyVariationHz = value(request == null ? null : request.frequencyVariationHz(), 0.0);
            double amplitudeVariation = value(request == null ? null : request.amplitudeVariation(), 0.0);
            int abruptEventEveryWindows = value(request == null ? null : request.abruptEventEveryWindows(), 0);
            double tonalFrequencyHz = value(request == null ? null : request.tonalFrequencyHz(), 0.0);
            double tonalAmplitude = value(request == null ? null : request.tonalAmplitude(), 0.0);
            if (baseFrequencyHz - frequencyVariationHz <= 0.0
                    || baseFrequencyHz + frequencyVariationHz >= SAMPLE_RATE_HZ / 2.0
                    || tonalFrequencyHz >= SAMPLE_RATE_HZ / 2.0
                    || (tonalAmplitude > 0.0 && tonalFrequencyHz <= 0.0)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "As frequências sintéticas devem permanecer positivas e abaixo de Nyquist.");
            }
            double maximumBaseAmplitude = amplitude * (1.0 + amplitudeVariation);
            if (maximumBaseAmplitude + tonalAmplitude > MAX_SYNTHETIC_SIGNAL_AMPLITUDE) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "A soma da amplitude base máxima e do tom adicional deve ser no máximo 0,95 para evitar recorte do PCM.");
            }
            return new DemoConfiguration(baseFrequencyHz, amplitude, durationMs, windowDurationMs, frequencyVariationHz,
                    amplitudeVariation, abruptEventEveryWindows, tonalFrequencyHz, tonalAmplitude);
        }

        private static double value(Double value, double defaultValue) { return value == null ? defaultValue : value; }
        private static int value(Integer value, int defaultValue) { return value == null ? defaultValue : value; }
    }
}
