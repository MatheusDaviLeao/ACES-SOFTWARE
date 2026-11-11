package br.usp.aces.dto;

import jakarta.validation.constraints.Size;

public record UpdateManagedEstablishmentRequest(@Size(max = 600) String description) { }
