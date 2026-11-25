package br.usp.aces.service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import br.usp.aces.dto.TechnicalDeviceResponse;
import br.usp.aces.dto.TechnicalEstablishmentResponse;
import br.usp.aces.model.Device;
import br.usp.aces.model.Establishment;
import br.usp.aces.repository.DeviceRepository;
import br.usp.aces.repository.EstablishmentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TechnicalCatalogService {
    private final EstablishmentRepository establishmentRepository;
    private final DeviceRepository deviceRepository;

    public TechnicalCatalogService(EstablishmentRepository establishmentRepository, DeviceRepository deviceRepository) {
        this.establishmentRepository = establishmentRepository;
        this.deviceRepository = deviceRepository;
    }

    @Transactional(readOnly = true)
    public List<TechnicalEstablishmentResponse> listMonitoredEstablishments() {
        return deviceRepository.findDistinctEstablishmentsWithDevices().stream()
                .filter(establishment -> !establishment.isSimulationEnvironment())
                .map(this::toEstablishmentResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<TechnicalDeviceResponse> listDevices(long establishmentId) {
        if (!establishmentRepository.existsById(establishmentId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Local não encontrado.");
        }
        return deviceRepository.findByEstablishmentIdOrderByDisplayNameAsc(establishmentId).stream()
                .map(this::toDeviceResponse).toList();
    }

    private TechnicalEstablishmentResponse toEstablishmentResponse(Establishment establishment) {
        List<Device> devices = deviceRepository.findByEstablishmentIdOrderByDisplayNameAsc(establishment.getId());
        Instant lastMeasurement = devices.stream().map(Device::getLastMeasurementAt).filter(value -> value != null)
                .max(Comparator.naturalOrder()).orElse(null);
        return new TechnicalEstablishmentResponse(establishment.getId(), establishment.getName(), establishment.getAddress(),
                establishment.getCategory(), devices.size(), lastMeasurement);
    }

    private TechnicalDeviceResponse toDeviceResponse(Device device) {
        return new TechnicalDeviceResponse(device.getId(), device.getDisplayName(), device.getHardwareVersion(),
                device.getStatus(), device.getLastMeasurementAt());
    }
}
