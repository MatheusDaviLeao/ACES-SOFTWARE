package br.usp.aces.repository;

import java.util.List;
import java.util.Optional;

import br.usp.aces.model.EstablishmentImage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EstablishmentImageRepository extends JpaRepository<EstablishmentImage, Long> {
    List<EstablishmentImage> findByEstablishmentIdOrderByIdAsc(long establishmentId);
    Optional<EstablishmentImage> findByIdAndEstablishmentId(long id, long establishmentId);
    long countByEstablishmentId(long establishmentId);
}
