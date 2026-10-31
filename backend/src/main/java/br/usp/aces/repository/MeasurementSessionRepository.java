package br.usp.aces.repository;

import br.usp.aces.model.MeasurementSession;
import br.usp.aces.model.MeasurementSessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface MeasurementSessionRepository extends JpaRepository<MeasurementSession, Long> {
    boolean existsByDeviceId(Long deviceId);

    @Query("""
            select count(session) from MeasurementSession session
            where session.device.establishment.id = :establishmentId
              and (:startedAfter is null or session.startedAt >= :startedAfter)
              and (:startedBefore is null or session.startedAt <= :startedBefore)
            """)
    long countByEstablishmentAndStartedAtBetween(@Param("establishmentId") Long establishmentId,
            @Param("startedAfter") Instant from, @Param("startedBefore") Instant to);

    @Query("""
            select session from MeasurementSession session
            where session.device.establishment.id = :establishmentId
              and (:deviceId is null or session.device.id = :deviceId)
              and (:startedAfter is null or session.startedAt >= :startedAfter)
              and (:startedBefore is null or session.startedAt <= :startedBefore)
              and (:status is null or session.status = :status)
            """)
    Page<MeasurementSession> findTechnicalHistory(
            @Param("establishmentId") Long establishmentId,
            @Param("deviceId") Long deviceId,
            @Param("startedAfter") Instant from,
            @Param("startedBefore") Instant to,
            @Param("status") MeasurementSessionStatus status,
            Pageable pageable);
}
