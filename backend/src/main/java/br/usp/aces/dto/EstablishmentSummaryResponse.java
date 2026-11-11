package br.usp.aces.dto;

import java.util.List;

public record EstablishmentSummaryResponse(
        long id,
        String name,
        String description,
        String address,
        String category,
        Double averageRating,
        long reviewCount,
        List<EstablishmentImageResponse> images) { }
