package br.usp.aces.repository;

import br.usp.aces.model.MeasurementSession;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasurementSessionRepository extends JpaRepository<MeasurementSession, Long> {
    boolean existsByDeviceId(Long deviceId);
}
