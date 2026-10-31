package br.usp.aces.repository;

import java.util.List;
import java.util.Optional;

import br.usp.aces.model.Device;
import br.usp.aces.model.Establishment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DeviceRepository extends JpaRepository<Device, Long> {
    Optional<Device> findFirstByEstablishmentIdOrderByIdAsc(Long establishmentId);
    List<Device> findByEstablishmentIdOrderByDisplayNameAsc(Long establishmentId);

    @Query("select distinct d.establishment from Device d order by d.establishment.name")
    List<Establishment> findDistinctEstablishmentsWithDevices();
}
