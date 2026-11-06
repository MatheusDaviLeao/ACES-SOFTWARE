package br.usp.aces.service;

import java.time.Duration;
import java.time.Instant;

import br.usp.aces.repository.AcousticMinuteSummaryRepository;
import br.usp.aces.repository.AcousticWindowRepository;
import br.usp.aces.repository.MeasurementSessionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Remove dados acústicos além do período de retenção configurado (sete dias por padrão). */
@Service
public class AcousticDataRetentionService {
    private final AcousticWindowRepository windowRepository;
    private final AcousticMinuteSummaryRepository summaryRepository;
    private final MeasurementSessionRepository sessionRepository;
    private final Duration retention;

    public AcousticDataRetentionService(AcousticWindowRepository windowRepository, AcousticMinuteSummaryRepository summaryRepository,
            MeasurementSessionRepository sessionRepository,
            @Value("${aces.retention.acoustic-data:PT168H}") Duration retention) {
        this.windowRepository = windowRepository;
        this.summaryRepository = summaryRepository;
        this.sessionRepository = sessionRepository;
        this.retention = retention;
    }

    @Scheduled(cron = "${aces.retention.purge-cron:0 15 3 * * *}")
    @Transactional
    public void purgeExpiredData() {
        Instant cutoff = Instant.now().minus(retention);
        windowRepository.deleteByCapturedAtBefore(cutoff);
        summaryRepository.deleteByBucketStartedAtBefore(cutoff);
        sessionRepository.deleteCompletedSessionsEndedBefore(cutoff);
    }
}
