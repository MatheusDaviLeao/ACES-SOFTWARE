package br.usp.aces.dto;

public record OwnReviewResponse(
        int rating,
        String comment,
        PerceptualAssessmentResponse perception) { }
