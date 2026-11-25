package br.usp.aces.service;

import br.usp.aces.dto.ContributionSummaryResponse;
import br.usp.aces.model.ReviewStatus;
import br.usp.aces.repository.PlaceReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContributionService {
    private final PlaceReviewRepository reviewRepository;

    public ContributionService(PlaceReviewRepository reviewRepository) {
        this.reviewRepository = reviewRepository;
    }

    @Transactional(readOnly = true)
    public ContributionSummaryResponse getSummary(long userId) {
        return new ContributionSummaryResponse(reviewRepository.countByAuthorIdAndStatus(userId, ReviewStatus.PUBLISHED));
    }
}
