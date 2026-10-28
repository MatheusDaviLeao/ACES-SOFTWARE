package br.usp.aces.dto;

public record EstablishmentSummaryResponse(
        long id,
        String name,
        String description,
        String address,
        String category,
        Double averageRating,
        long reviewCount) { }
