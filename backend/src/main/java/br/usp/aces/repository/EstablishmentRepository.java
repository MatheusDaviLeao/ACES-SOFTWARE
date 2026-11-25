package br.usp.aces.repository;

import br.usp.aces.model.Establishment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EstablishmentRepository extends JpaRepository<Establishment, Long> {
    java.util.Optional<Establishment> findFirstByName(String name);
    java.util.Optional<Establishment> findFirstBySimulationEnvironmentTrue();
    java.util.List<Establishment> findBySimulationEnvironmentFalse();
}
