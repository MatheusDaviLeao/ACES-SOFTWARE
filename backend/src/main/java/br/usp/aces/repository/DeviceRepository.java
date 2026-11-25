package br.usp.aces.repository;

import java.util.List;
import java.util.Optional;

import br.usp.aces.model.Device;
import br.usp.aces.model.Establishment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DeviceRepository extends JpaRepository<Device, Long> {
    Optional<Device> findFirstByEstablishmentIdOrderByIdAsc(Long establishmentId);
    Optional<Device> findFirstByEstablishmentIdAndHardwareVersion(Long establishmentId, String hardwareVersion);
    List<Device> findByEstablishmentIdOrderByDisplayNameAsc(Long establishmentId);
    boolean existsByEstablishmentIdAndDisplayNameIgnoreCase(Long establishmentId, String displayName);
    boolean existsByEstablishmentIdAndDisplayNameIgnoreCaseAndIdNot(Long establishmentId, String displayName, Long id);
    boolean existsByIdAndEstablishmentId(Long id, Long establishmentId);
    boolean existsByEstablishmentId(Long establishmentId);
    boolean existsByDeviceCode(String deviceCode);
    Optional<Device> findByDeviceCode(String deviceCode);

    @Query("select distinct d.establishment from Device d order by d.establishment.name")
    List<Establishment> findDistinctEstablishmentsWithDevices();
}
