package br.usp.aces.dto;

import br.usp.aces.model.ReviewStatus;
import jakarta.validation.constraints.NotNull;

public record ModerateReviewRequest(@NotNull ReviewStatus status) { }
