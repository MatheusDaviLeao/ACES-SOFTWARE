package br.usp.aces.dto;

import java.time.Instant;

import br.usp.aces.model.ReviewStatus;

public record ReviewResponse(
        long id,
        int rating,
        String comment,
        String authorDisplayName,
        Instant createdAt,
        Instant updatedAt,
        ReviewStatus status) { }
