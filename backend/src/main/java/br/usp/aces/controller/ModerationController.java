package br.usp.aces.controller;

import java.util.List;

import br.usp.aces.dto.ModerateReviewRequest;
import br.usp.aces.dto.ModerationReviewResponse;
import br.usp.aces.model.ReviewStatus;
import br.usp.aces.service.PlaceService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/moderation/reviews")
@PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
public class ModerationController {
    private final PlaceService placeService;

    public ModerationController(PlaceService placeService) {
        this.placeService = placeService;
    }

    @GetMapping
    public List<ModerationReviewResponse> list(@RequestParam(required = false) Long establishmentId,
            @RequestParam(required = false) Integer rating, @RequestParam(required = false) String author,
            @RequestParam(defaultValue = "PUBLISHED") ReviewStatus status) {
        return placeService.listReviewsForModeration(establishmentId, rating, author, status);
    }

    @PatchMapping("/{reviewId}")
    public ModerationReviewResponse moderate(@PathVariable long reviewId, @Valid @RequestBody ModerateReviewRequest request) {
        return placeService.moderateReview(reviewId, request.status());
    }
}
