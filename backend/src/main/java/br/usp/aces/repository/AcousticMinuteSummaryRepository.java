package br.usp.aces.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import br.usp.aces.model.AcousticMinuteSummary;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AcousticMinuteSummaryRepository extends JpaRepository<AcousticMinuteSummary, Long> {
    Optional<AcousticMinuteSummary> findBySessionIdAndBucketStartedAt(Long sessionId, Instant bucketStartedAt);
    List<AcousticMinuteSummary> findByEstablishmentIdAndBucketStartedAtGreaterThanEqualAndBucketStartedAtLessThanOrderByBucketStartedAtAsc(
            Long establishmentId, Instant from, Instant to);
    long deleteByBucketStartedAtBefore(Instant cutoff);
}
