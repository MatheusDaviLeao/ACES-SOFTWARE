package br.usp.aces.repository;

import java.util.Optional;

import br.usp.aces.model.Device;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceRepository extends JpaRepository<Device, Long> {
    Optional<Device> findFirstByEstablishmentIdOrderByIdAsc(Long establishmentId);
}
