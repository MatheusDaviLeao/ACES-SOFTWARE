package br.usp.aces.repository;

import java.util.List;
import java.util.Optional;

import br.usp.aces.model.AcousticWindow;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AcousticWindowRepository extends JpaRepository<AcousticWindow, Long> {
    List<AcousticWindow> findBySessionIdOrderBySequenceAsc(Long sessionId);
    Optional<AcousticWindow> findFirstBySessionIdOrderBySequenceDesc(Long sessionId);
    long countBySessionId(Long sessionId);
}
