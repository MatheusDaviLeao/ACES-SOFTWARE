package br.usp.aces.dto;

/**
 * Resumo de contribuições públicas de uma pessoa à comunidade.
 * Avaliações removidas não são contabilizadas.
 */
public record ContributionSummaryResponse(long publishedReviewCount) { }
