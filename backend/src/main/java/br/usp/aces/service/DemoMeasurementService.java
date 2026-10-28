package br.usp.aces.service;

import java.time.Instant;
import java.util.List;

import br.usp.aces.dto.FrequencyBandEnergyResponse;
import br.usp.aces.dto.MeasurementWindowResponse;
import br.usp.aces.dto.SessionMeasurementsResponse;
import br.usp.aces.dsp.AcousticMetrics;
import br.usp.aces.dsp.AcousticProcessingService;
import br.usp.aces.dsp.FrequencyBandEnergy;
import br.usp.aces.dsp.PcmFormat;
import br.usp.aces.dsp.SineWaveGenerator;
import br.usp.aces.dsp.SpectrumAnalysis;
import br.usp.aces.dsp.SpectrumAnalyzer;
import br.usp.aces.model.AcousticWindow;
import br.usp.aces.model.Device;
import br.usp.aces.model.DeviceStatus;
import br.usp.aces.model.Establishment;
import br.usp.aces.model.MeasurementQuality;
import br.usp.aces.model.MeasurementSession;
import br.usp.aces.repository.AcousticWindowRepository;
import br.usp.aces.repository.DeviceRepository;
import br.usp.aces.repository.EstablishmentRepository;
import br.usp.aces.repository.MeasurementSessionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Produz dados sintéticos apenas para demonstrar o fluxo da Sprint 1. */
@Service
public class DemoMeasurementService {

    private static final String DEMO_ESTABLISHMENT_NAME = "ACES — Fonte sintética";
    private static final int DEMO_SAMPLE_COUNT = 4_800;

    private final EstablishmentRepository establishmentRepository;
    private final DeviceRepository deviceRepository;
    private final MeasurementSessionRepository sessionRepository;
    private final AcousticWindowRepository windowRepository;
    private final AcousticProcessingService processingService = new AcousticProcessingService();
    private final SpectrumAnalyzer spectrumAnalyzer = new SpectrumAnalyzer();
    private final SineWaveGenerator sineWaveGenerator = new SineWaveGenerator();

    public DemoMeasurementService(EstablishmentRepository establishmentRepository, DeviceRepository deviceRepository,
            MeasurementSessionRepository sessionRepository, AcousticWindowRepository windowRepository) {
        this.establishmentRepository = establishmentRepository;
        this.deviceRepository = deviceRepository;
        this.sessionRepository = sessionRepository;
        this.windowRepository = windowRepository;
    }

    @Transactional
    public SessionMeasurementsResponse createDemoSession() {
        Device device = getOrCreateDemoDevice();
        Instant capturedAt = Instant.now();
        PcmFormat format = PcmFormat.PCM_SIGNED_16_LE_MONO_48_KHZ;
        MeasurementSession session = sessionRepository.save(new MeasurementSession(
                device, capturedAt, format.sampleRateHz(), format.bitsPerSample(), format.channels()));

        double[] samples = sineWaveGenerator.generate(1_000.0, 0.5, format.sampleRateHz(), DEMO_SAMPLE_COUNT);
        AcousticMetrics metrics = processingService.analyze(samples, format.sampleRateHz());
        SpectrumAnalysis spectrum = spectrumAnalyzer.analyze(samples, format.sampleRateHz());
        AcousticWindow window = windowRepository.save(new AcousticWindow(
                session, 1, capturedAt, metrics.durationMs(), metrics.sampleCount(), metrics.rms(), metrics.rmsDbfs(),
                metrics.peak(), metrics.peakDbfs(), bandPower(spectrum, "low"), bandPower(spectrum, "mid"),
                bandPower(spectrum, "high"), bandPower(spectrum, "very-high"), MeasurementQuality.SYNTHETIC,
                false, true));

        session.complete(capturedAt.plusMillis(Math.round(metrics.durationMs())));
        return toResponse(session, List.of(window));
    }

    @Transactional(readOnly = true)
    public SessionMeasurementsResponse getSessionMeasurements(long sessionId) {
        MeasurementSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sessão não encontrada."));
        return toResponse(session, windowRepository.findBySessionIdOrderBySequenceAsc(sessionId));
    }

    private Device getOrCreateDemoDevice() {
        Establishment establishment = establishmentRepository.findFirstByName(DEMO_ESTABLISHMENT_NAME)
                .orElseGet(() -> establishmentRepository.save(new Establishment(DEMO_ESTABLISHMENT_NAME)));
        return deviceRepository.findFirstByEstablishmentIdOrderByIdAsc(establishment.getId())
                .orElseGet(() -> deviceRepository.save(new Device(establishment, "simulator-1.0", DeviceStatus.ACTIVE)));
    }

    private double bandPower(SpectrumAnalysis spectrum, String name) {
        return spectrum.bands().stream()
                .filter(band -> band.name().equals(name))
                .findFirst()
                .map(FrequencyBandEnergy::power)
                .orElseThrow(() -> new IllegalStateException("Banda ausente: " + name));
    }

    private SessionMeasurementsResponse toResponse(MeasurementSession session, List<AcousticWindow> windows) {
        List<MeasurementWindowResponse> measurements = windows.stream().map(this::toResponse).toList();
        return new SessionMeasurementsResponse(
                session.getDevice().getEstablishment().getId(), session.getDevice().getId(), session.getId(),
                session.getStatus(), session.getSampleRateHz(), measurements);
    }

    private MeasurementWindowResponse toResponse(AcousticWindow window) {
        return new MeasurementWindowResponse(
                window.getSequence(), window.getCapturedAt(), window.getDurationMs(), window.getSampleCount(),
                window.getRms(), window.getRmsDbfs(), window.getPeak(), window.getPeakDbfs(),
                List.of(
                        new FrequencyBandEnergyResponse("low", 20, 250, window.getLowBandPower()),
                        new FrequencyBandEnergyResponse("mid", 250, 2_000, window.getMidBandPower()),
                        new FrequencyBandEnergyResponse("high", 2_000, 8_000, window.getHighBandPower()),
                        new FrequencyBandEnergyResponse("very-high", 8_000, 20_000, window.getVeryHighBandPower())),
                window.getQuality(), window.isCalibrated(), window.isSynthetic());
    }
}
