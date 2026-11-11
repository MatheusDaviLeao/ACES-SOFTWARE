package br.usp.aces.controller;

import br.usp.aces.dto.CreateDeviceRequest;
import br.usp.aces.dto.ManagedDeviceResponse;
import br.usp.aces.dto.UpdateDeviceRequest;
import br.usp.aces.service.DeviceManagementService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/devices")
public class AdminDeviceController {
    private final DeviceManagementService deviceManagementService;

    public AdminDeviceController(DeviceManagementService deviceManagementService) {
        this.deviceManagementService = deviceManagementService;
    }

    @GetMapping
    public List<ManagedDeviceResponse> list(@RequestParam long establishmentId) {
        return deviceManagementService.listByEstablishment(establishmentId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ManagedDeviceResponse create(@Valid @RequestBody CreateDeviceRequest request) {
        return deviceManagementService.create(request);
    }

    @PatchMapping("/{deviceId}")
    public ManagedDeviceResponse update(@PathVariable long deviceId, @Valid @RequestBody UpdateDeviceRequest request) {
        return deviceManagementService.update(deviceId, request);
    }

    @DeleteMapping("/{deviceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long deviceId) {
        deviceManagementService.delete(deviceId);
    }
}
