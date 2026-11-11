package br.usp.aces.service;

import br.usp.aces.dto.CreateDeviceRequest;
import br.usp.aces.dto.ManagedDeviceResponse;
import br.usp.aces.dto.UpdateDeviceRequest;
import br.usp.aces.model.Device;
import br.usp.aces.model.Establishment;
import br.usp.aces.repository.DeviceRepository;
import br.usp.aces.repository.EstablishmentRepository;
import br.usp.aces.repository.MeasurementSessionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DeviceManagementService {
    private final DeviceRepository deviceRepository;
    private final EstablishmentRepository establishmentRepository;
    private final MeasurementSessionRepository sessionRepository;
    private final DeviceCodeService deviceCodeService;

    public DeviceManagementService(DeviceRepository deviceRepository, EstablishmentRepository establishmentRepository,
            MeasurementSessionRepository sessionRepository, DeviceCodeService deviceCodeService) {
        this.deviceRepository = deviceRepository;
        this.establishmentRepository = establishmentRepository;
        this.sessionRepository = sessionRepository;
        this.deviceCodeService = deviceCodeService;
    }

    @Transactional
    public ManagedDeviceResponse create(CreateDeviceRequest request) {
        Establishment establishment = requireEstablishment(request.establishmentId());
        String displayName = request.displayName().trim();
        ensureDisplayNameAvailable(establishment.getId(), displayName, null);
        Device device = deviceRepository.save(new Device(establishment, displayName, request.hardwareVersion().trim(), request.status(),
                deviceCodeService.generateAvailableCode()));
        return toResponse(device);
    }

    @Transactional(readOnly = true)
    public List<ManagedDeviceResponse> listByEstablishment(long establishmentId) {
        requireEstablishment(establishmentId);
        return deviceRepository.findByEstablishmentIdOrderByDisplayNameAsc(establishmentId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ManagedDeviceResponse update(long deviceId, UpdateDeviceRequest request) {
        Device device = deviceRepository.findById(deviceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dispositivo não encontrado."));
        Establishment establishment = requireEstablishment(request.establishmentId());
        if (!device.getEstablishment().getId().equals(establishment.getId()) && sessionRepository.existsByDeviceId(deviceId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Não é possível mover um dispositivo que já possui sessões; cadastre outro dispositivo no novo local.");
        }
        String displayName = request.displayName().trim();
        ensureDisplayNameAvailable(establishment.getId(), displayName, deviceId);
        device.updateConfiguration(establishment, displayName, request.hardwareVersion().trim(), request.status());
        return toResponse(deviceRepository.save(device));
    }

    @Transactional
    public void delete(long deviceId) {
        Device device = deviceRepository.findById(deviceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dispositivo não encontrado."));
        if (sessionRepository.existsByDeviceId(deviceId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Não é possível remover um dispositivo que possui sessões de medição.");
        }
        deviceRepository.delete(device);
    }

    private Establishment requireEstablishment(long establishmentId) {
        return establishmentRepository.findById(establishmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Local não encontrado."));
    }

    private void ensureDisplayNameAvailable(long establishmentId, String displayName, Long currentDeviceId) {
        boolean exists = currentDeviceId == null
                ? deviceRepository.existsByEstablishmentIdAndDisplayNameIgnoreCase(establishmentId, displayName)
                : deviceRepository.existsByEstablishmentIdAndDisplayNameIgnoreCaseAndIdNot(establishmentId, displayName, currentDeviceId);
        if (exists) throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um dispositivo com este nome neste local.");
    }

    private ManagedDeviceResponse toResponse(Device device) {
        return new ManagedDeviceResponse(device.getId(), device.getEstablishment().getId(), device.getEstablishment().getName(),
                device.getDisplayName(), device.getDeviceCode(), device.getHardwareVersion(), device.getStatus(), device.getLastMeasurementAt());
    }
}
