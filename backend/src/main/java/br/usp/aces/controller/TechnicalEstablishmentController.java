package br.usp.aces.controller;

import java.util.List;

import br.usp.aces.dto.TechnicalDeviceResponse;
import br.usp.aces.dto.TechnicalEstablishmentResponse;
import br.usp.aces.service.TechnicalCatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/internal/establishments")
public class TechnicalEstablishmentController {
    private final TechnicalCatalogService technicalCatalogService;

    public TechnicalEstablishmentController(TechnicalCatalogService technicalCatalogService) {
        this.technicalCatalogService = technicalCatalogService;
    }

    @GetMapping
    public List<TechnicalEstablishmentResponse> listMonitoredEstablishments() {
        return technicalCatalogService.listMonitoredEstablishments();
    }

    @GetMapping("/{establishmentId}/devices")
    public List<TechnicalDeviceResponse> listDevices(@PathVariable long establishmentId) {
        return technicalCatalogService.listDevices(establishmentId);
    }
}
