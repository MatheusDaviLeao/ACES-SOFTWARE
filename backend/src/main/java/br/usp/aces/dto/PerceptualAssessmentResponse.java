package br.usp.aces.dto;

import java.time.LocalDate;

public record PerceptualAssessmentResponse(
        String questionnaireVersion,
        int intensityComfortRating,
        int soundPredictabilityRating,
        int repetitiveSoundComfortRating,
        int conversationEaseRating,
        LocalDate visitDate,
        boolean researchConsent) { }
