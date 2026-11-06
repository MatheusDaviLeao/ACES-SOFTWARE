package br.usp.aces.repository;

import br.usp.aces.model.MeasurementSession;
import br.usp.aces.model.MeasurementSessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface MeasurementSessionRepository extends JpaRepository<MeasurementSession, Long> {
    boolean existsByDeviceId(Long deviceId);

    List<MeasurementSession> findByDeviceIdAndStatus(Long deviceId, MeasurementSessionStatus status);

    @Modifying
    @Query("delete from MeasurementSession session where session.status <> br.usp.aces.model.MeasurementSessionStatus.ACTIVE and session.endedAt < :cutoff")
    long deleteCompletedSessionsEndedBefore(@Param("cutoff") Instant cutoff);

    @Query("""
            select count(session) from MeasurementSession session
            where session.device.establishment.id = :establishmentId
              and session.startedAt >= coalesce(:startedAfter, session.startedAt)
              and session.startedAt <= coalesce(:startedBefore, session.startedAt)
            """)
    long countByEstablishmentAndStartedAtBetween(@Param("establishmentId") Long establishmentId,
            @Param("startedAfter") Instant from, @Param("startedBefore") Instant to);

    @Query("""
            select session from MeasurementSession session
            where session.device.establishment.id = :establishmentId
              and session.device.id = coalesce(:deviceId, session.device.id)
              and session.startedAt >= coalesce(:startedAfter, session.startedAt)
              and session.startedAt <= coalesce(:startedBefore, session.startedAt)
              and session.status = coalesce(:status, session.status)
            """)
    Page<MeasurementSession> findTechnicalHistory(
            @Param("establishmentId") Long establishmentId,
            @Param("deviceId") Long deviceId,
            @Param("startedAfter") Instant from,
            @Param("startedBefore") Instant to,
            @Param("status") MeasurementSessionStatus status,
            Pageable pageable);
}
