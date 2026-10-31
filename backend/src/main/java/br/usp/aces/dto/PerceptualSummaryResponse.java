package br.usp.aces.dto;

public record PerceptualSummaryResponse(
        boolean available,
        int responseCount,
        PerceptualDimensionSummaryResponse intensityComfort,
        PerceptualDimensionSummaryResponse soundPredictability,
        PerceptualDimensionSummaryResponse repetitiveSoundComfort,
        PerceptualDimensionSummaryResponse conversationEase) { }
