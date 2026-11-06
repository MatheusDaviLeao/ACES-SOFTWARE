package br.usp.aces.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import br.usp.aces.model.AcousticMinuteSummary;
import br.usp.aces.model.AcousticWindow;
import br.usp.aces.repository.AcousticMinuteSummaryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AcousticMinuteSummaryService {
    private final AcousticMinuteSummaryRepository summaryRepository;

    public AcousticMinuteSummaryService(AcousticMinuteSummaryRepository summaryRepository) {
        this.summaryRepository = summaryRepository;
    }

    @Transactional
    public void record(AcousticWindow window) {
        Instant bucket = window.getCapturedAt().truncatedTo(ChronoUnit.MINUTES);
        AcousticMinuteSummary summary = summaryRepository.findBySessionIdAndBucketStartedAt(window.getSession().getId(), bucket)
                .map(existing -> {
                    existing.addWindow(window);
                    return existing;
                }).orElseGet(() -> new AcousticMinuteSummary(window, bucket));
        summaryRepository.save(summary);
    }
}
