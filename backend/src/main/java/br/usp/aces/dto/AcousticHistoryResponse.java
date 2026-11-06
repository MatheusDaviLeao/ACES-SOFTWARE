package br.usp.aces.dto;

import java.time.Instant;
import java.util.List;

public record AcousticHistoryResponse(Instant from, Instant to, List<AcousticHistoryPointResponse> points) { }
