package br.usp.aces.controller;

import java.util.List;

import br.usp.aces.dto.EstablishmentDetailsResponse;
import br.usp.aces.dto.EstablishmentSummaryResponse;
import br.usp.aces.dto.ReviewResponse;
import br.usp.aces.dto.UpsertReviewRequest;
import br.usp.aces.service.PlaceService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.ResponseEntity;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/establishments")
public class EstablishmentController {
    private final PlaceService placeService;

    public EstablishmentController(PlaceService placeService) {
        this.placeService = placeService;
    }

    @GetMapping
    public List<EstablishmentSummaryResponse> list() {
        return placeService.listEstablishments();
    }

    @GetMapping("/{establishmentId}")
    public EstablishmentDetailsResponse get(@PathVariable long establishmentId) {
        return placeService.getEstablishment(establishmentId);
    }

    @GetMapping("/{establishmentId}/images/{imageId}")
    public ResponseEntity<byte[]> getImage(@PathVariable long establishmentId, @PathVariable long imageId) {
        br.usp.aces.model.EstablishmentImage image = placeService.getImage(establishmentId, imageId);
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(java.time.Duration.ofDays(30)))
                .contentType(MediaType.parseMediaType(image.getContentType())).body(image.getContent());
    }

    @PutMapping("/{establishmentId}/review")
    public ReviewResponse upsertReview(@PathVariable long establishmentId, @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpsertReviewRequest request) {
        return placeService.upsertReview(establishmentId, Long.parseLong(jwt.getSubject()), request);
    }

    @GetMapping("/{establishmentId}/my-review")
    public ResponseEntity<br.usp.aces.dto.OwnReviewResponse> getOwnReview(@PathVariable long establishmentId,
            @AuthenticationPrincipal Jwt jwt) {
        br.usp.aces.dto.OwnReviewResponse review = placeService.getOwnReview(establishmentId, Long.parseLong(jwt.getSubject()));
        return review == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(review);
    }
}
