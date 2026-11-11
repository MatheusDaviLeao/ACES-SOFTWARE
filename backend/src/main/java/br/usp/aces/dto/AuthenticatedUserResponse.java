package br.usp.aces.dto;

import br.usp.aces.model.UserRole;

public record AuthenticatedUserResponse(long id, String email, String displayName, UserRole role, Long establishmentId) {
}
