package br.usp.aces.dto;

import java.util.List;

public record TechnicalSessionHistoryResponse(
        List<TechnicalSessionSummaryResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages) { }
