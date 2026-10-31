package br.usp.aces.service;

import java.time.Instant;

import br.usp.aces.dto.TechnicalSessionHistoryResponse;
import br.usp.aces.dto.TechnicalSessionSummaryResponse;
import br.usp.aces.model.AcousticWindow;
import br.usp.aces.model.MeasurementSession;
import br.usp.aces.model.MeasurementSessionStatus;
import br.usp.aces.repository.AcousticWindowRepository;
import br.usp.aces.repository.DeviceRepository;
import br.usp.aces.repository.EstablishmentRepository;
import br.usp.aces.repository.MeasurementSessionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TechnicalSessionHistoryService {
    private final EstablishmentRepository establishmentRepository;
    private final DeviceRepository deviceRepository;
    private final MeasurementSessionRepository sessionRepository;
    private final AcousticWindowRepository windowRepository;

    public TechnicalSessionHistoryService(EstablishmentRepository establishmentRepository, DeviceRepository deviceRepository,
            MeasurementSessionRepository sessionRepository, AcousticWindowRepository windowRepository) {
        this.establishmentRepository = establishmentRepository;
        this.deviceRepository = deviceRepository;
        this.sessionRepository = sessionRepository;
        this.windowRepository = windowRepository;
    }

    @Transactional(readOnly = true)
    public TechnicalSessionHistoryResponse findHistory(long establishmentId, Long deviceId, Instant from, Instant to,
            MeasurementSessionStatus status, int page, int size) {
        if (!establishmentRepository.existsById(establishmentId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Local não encontrado.");
        }
        if (deviceId != null && !deviceRepository.existsByIdAndEstablishmentId(deviceId, establishmentId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Dispositivo não encontrado neste local.");
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O início do período deve ser anterior ao fim.");
        }
        Page<MeasurementSession> sessions = sessionRepository.findTechnicalHistory(establishmentId, deviceId, from, to, status,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "startedAt")));
        return new TechnicalSessionHistoryResponse(sessions.getContent().stream().map(this::toSummary).toList(),
                sessions.getNumber(), sessions.getSize(), sessions.getTotalElements(), sessions.getTotalPages());
    }

    private TechnicalSessionSummaryResponse toSummary(MeasurementSession session) {
        AcousticWindow latestWindow = windowRepository.findFirstBySessionIdOrderBySequenceDesc(session.getId()).orElse(null);
        return new TechnicalSessionSummaryResponse(session.getId(), session.getDevice().getId(), session.getDevice().getDisplayName(),
                session.getStartedAt(), session.getEndedAt(), session.getStatus(), session.getSampleRateHz(), session.getBitsPerSample(),
                session.getChannels(), windowRepository.countBySessionId(session.getId()),
                latestWindow == null ? null : latestWindow.getCapturedAt(),
                latestWindow == null ? null : latestWindow.getQuality(),
                latestWindow == null ? null : latestWindow.isSynthetic());
    }
}
