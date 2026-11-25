package br.usp.aces.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import br.usp.aces.model.AcousticWindow;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AcousticWindowRepository extends JpaRepository<AcousticWindow, Long> {
    List<AcousticWindow> findBySessionIdOrderBySequenceAsc(Long sessionId);
    List<AcousticWindow> findBySessionIdAndCapturedAtGreaterThanEqualOrderBySequenceAsc(Long sessionId, Instant capturedAt);
    Optional<AcousticWindow> findFirstBySessionIdOrderBySequenceDesc(Long sessionId);
    List<AcousticWindow> findBySessionDeviceEstablishmentIdAndCapturedAtGreaterThanEqualAndCapturedAtLessThanOrderByCapturedAtAsc(
            Long establishmentId, Instant from, Instant to);
    long countBySessionId(Long sessionId);
    long deleteByCapturedAtBefore(Instant cutoff);
}
