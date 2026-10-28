package br.usp.aces.dto;

import java.time.Instant;

public record AuthResponse(String accessToken, Instant expiresAt, AuthenticatedUserResponse user) {
}
