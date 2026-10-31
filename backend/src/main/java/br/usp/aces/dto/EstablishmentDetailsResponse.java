package br.usp.aces.dto;

import java.util.List;

public record EstablishmentDetailsResponse(
        long id,
        String name,
        String description,
        String address,
        String category,
        Double averageRating,
        long reviewCount,
        PerceptualSummaryResponse perceptualSummary,
        List<ReviewResponse> reviews) { }
