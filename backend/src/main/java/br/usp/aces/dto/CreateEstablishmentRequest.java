package br.usp.aces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateEstablishmentRequest(
        @NotBlank @Size(max = 160) String name,
        @Size(max = 600) String description,
        @Size(max = 240) String address,
        @Size(max = 80) String category) { }
