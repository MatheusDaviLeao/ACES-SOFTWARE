package br.usp.aces.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PastOrPresent;

public record PerceptualAssessmentRequest(
        @Min(1) @Max(5) Integer intensityComfortRating,
        @Min(1) @Max(5) Integer soundPredictabilityRating,
        @Min(1) @Max(5) Integer repetitiveSoundComfortRating,
        @Min(1) @Max(5) Integer conversationEaseRating,
        @PastOrPresent LocalDate visitDate,
        Boolean researchConsent) { }
