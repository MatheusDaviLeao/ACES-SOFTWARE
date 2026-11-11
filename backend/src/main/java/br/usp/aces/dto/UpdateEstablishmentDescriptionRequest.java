package br.usp.aces.dto;

import jakarta.validation.constraints.Size;

public record UpdateEstablishmentDescriptionRequest(@Size(max = 600) String description) { }
