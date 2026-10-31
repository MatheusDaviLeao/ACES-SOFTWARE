package br.usp.aces.dto;

import br.usp.aces.model.DeviceStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateDeviceRequest(
        @NotNull Long establishmentId,
        @NotBlank @Size(max = 100) String displayName,
        @NotBlank @Size(max = 80) String hardwareVersion,
        @NotNull DeviceStatus status) { }
