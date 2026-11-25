package br.usp.aces.repository;

import java.util.List;
import java.util.Optional;

import br.usp.aces.model.PlaceReview;
import br.usp.aces.model.ReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PlaceReviewRepository extends JpaRepository<PlaceReview, Long>, JpaSpecificationExecutor<PlaceReview> {
    Optional<PlaceReview> findByEstablishmentIdAndAuthorId(Long establishmentId, Long authorId);
    List<PlaceReview> findByEstablishmentIdAndStatusOrderByCreatedAtDesc(Long establishmentId, ReviewStatus status);
    List<PlaceReview> findAllByOrderByCreatedAtDesc();
    long countByEstablishmentIdAndStatus(Long establishmentId, ReviewStatus status);
    long countByAuthorIdAndStatus(Long authorId, ReviewStatus status);
    List<PlaceReview> findByEstablishmentIdAndStatus(Long establishmentId, ReviewStatus status);
    boolean existsByEstablishmentId(Long establishmentId);

}
