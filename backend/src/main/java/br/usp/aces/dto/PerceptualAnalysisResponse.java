package br.usp.aces.dto;

import java.time.Instant;

public record PerceptualAnalysisResponse(
        Instant from,
        Instant to,
        PerceptualSummaryResponse consentedResponses,
        long objectiveSessionCount) { }
