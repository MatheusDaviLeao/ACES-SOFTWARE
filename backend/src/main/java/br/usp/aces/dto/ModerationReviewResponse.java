package br.usp.aces.dto;

import java.time.Instant;

import br.usp.aces.model.ReviewStatus;

public record ModerationReviewResponse(
        long id,
        long establishmentId,
        String establishmentName,
        long authorId,
        String authorDisplayName,
        String authorEmail,
        int rating,
        String comment,
        ReviewStatus status,
        Instant createdAt,
        Instant updatedAt) { }
