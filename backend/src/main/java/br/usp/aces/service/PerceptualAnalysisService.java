package br.usp.aces.service;

import java.time.Instant;
import java.util.List;

import br.usp.aces.dto.PerceptualAnalysisResponse;
import br.usp.aces.model.PerceptualAssessment;
import br.usp.aces.model.ReviewStatus;
import br.usp.aces.repository.EstablishmentRepository;
import br.usp.aces.repository.MeasurementSessionRepository;
import br.usp.aces.repository.PerceptualAssessmentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PerceptualAnalysisService {
    private final EstablishmentRepository establishmentRepository;
    private final PerceptualAssessmentRepository assessmentRepository;
    private final MeasurementSessionRepository sessionRepository;

    public PerceptualAnalysisService(EstablishmentRepository establishmentRepository,
            PerceptualAssessmentRepository assessmentRepository, MeasurementSessionRepository sessionRepository) {
        this.establishmentRepository = establishmentRepository;
        this.assessmentRepository = assessmentRepository;
        this.sessionRepository = sessionRepository;
    }

    @Transactional(readOnly = true)
    public PerceptualAnalysisResponse analyze(long establishmentId, Instant from, Instant to) {
        if (!establishmentRepository.existsById(establishmentId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Local não encontrado.");
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O início do período deve ser anterior ao fim.");
        }
        List<PerceptualAssessment> responses = assessmentRepository.findConsentedByEstablishmentAndPeriod(
                establishmentId, ReviewStatus.PUBLISHED, from, to);
        long sessions = sessionRepository.countByEstablishmentAndStartedAtBetween(establishmentId, from, to);
        return new PerceptualAnalysisResponse(from, to, PerceptualSummaryFactory.summarize(responses), sessions);
    }
}
