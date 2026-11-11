package br.usp.aces.dto;

import br.usp.aces.model.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateStaffUserRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 80) String displayName,
        @NotBlank @Size(min = 10, max = 72) String password,
        @NotNull UserRole role,
        Long establishmentId) { }
