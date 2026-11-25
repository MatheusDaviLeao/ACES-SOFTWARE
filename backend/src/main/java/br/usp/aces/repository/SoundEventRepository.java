package br.usp.aces.repository;

import java.util.List;
import br.usp.aces.model.SoundEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

public interface SoundEventRepository extends JpaRepository<SoundEvent, Long> {
    List<SoundEvent> findByEstablishmentIdOrderByStartedAtDesc(Long establishmentId);
    List<SoundEvent> findByMeasurementSessionIdOrderByStartedAtDesc(Long measurementSessionId);
    List<SoundEvent> findByEstablishmentIdAndStartedAtLessThanAndEndedAtGreaterThanOrderByStartedAtAsc(
            Long establishmentId, java.time.Instant endsAfter, java.time.Instant startsBefore);

    @Modifying
    @Transactional
    void deleteByEstablishmentIdAndSource(Long establishmentId, String source);
}
