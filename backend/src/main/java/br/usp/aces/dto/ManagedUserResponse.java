package br.usp.aces.dto;

import java.time.Instant;

import br.usp.aces.model.UserRole;
import br.usp.aces.model.UserStatus;

public record ManagedUserResponse(long id, String email, String displayName, UserRole role, UserStatus status,
        Long establishmentId, Instant createdAt) { }
