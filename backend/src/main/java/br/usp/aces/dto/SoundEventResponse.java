package br.usp.aces.dto;

import java.time.Instant;

public record SoundEventResponse(long id, String description, String displayGroup, String className, Instant startedAt,
        Instant endedAt, double durationSeconds, double maxScore, String source, String modelVersion) { }
