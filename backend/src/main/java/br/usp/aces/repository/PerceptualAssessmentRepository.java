package br.usp.aces.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import br.usp.aces.model.PerceptualAssessment;
import br.usp.aces.model.ReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PerceptualAssessmentRepository extends JpaRepository<PerceptualAssessment, Long> {
    Optional<PerceptualAssessment> findByReviewId(Long reviewId);

    @Query("""
            select assessment from PerceptualAssessment assessment
            where assessment.review.establishment.id = :establishmentId
              and assessment.review.status = :status
            """)
    List<PerceptualAssessment> findPublicByEstablishmentId(@Param("establishmentId") Long establishmentId,
            @Param("status") ReviewStatus status);

    @Query("""
            select assessment from PerceptualAssessment assessment
            where assessment.review.establishment.id = :establishmentId
              and assessment.review.status = :status
              and assessment.researchConsentAt is not null
              and (:from is null or assessment.review.updatedAt >= :from)
              and (:to is null or assessment.review.updatedAt <= :to)
            """)
    List<PerceptualAssessment> findConsentedByEstablishmentAndPeriod(@Param("establishmentId") Long establishmentId,
            @Param("status") ReviewStatus status, @Param("from") Instant from, @Param("to") Instant to);
}
