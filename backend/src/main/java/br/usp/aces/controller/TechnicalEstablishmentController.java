package br.usp.aces.controller;

import java.util.List;

import br.usp.aces.dto.TechnicalDeviceResponse;
import br.usp.aces.dto.TechnicalEstablishmentResponse;
import br.usp.aces.dto.TechnicalSessionHistoryResponse;
import br.usp.aces.dto.PerceptualAnalysisResponse;
import br.usp.aces.service.TechnicalCatalogService;
import br.usp.aces.service.TechnicalSessionHistoryService;
import br.usp.aces.service.PerceptualAnalysisService;
import br.usp.aces.service.AcousticHistoryService;
import br.usp.aces.service.AcousticOverviewService;
import br.usp.aces.model.MeasurementSessionStatus;
import java.time.Instant;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/internal/establishments")
@Validated
public class TechnicalEstablishmentController {
    private final TechnicalCatalogService technicalCatalogService;
    private final TechnicalSessionHistoryService technicalSessionHistoryService;
    private final PerceptualAnalysisService perceptualAnalysisService;
    private final AcousticHistoryService acousticHistoryService;
    private final AcousticOverviewService acousticOverviewService;

    public TechnicalEstablishmentController(TechnicalCatalogService technicalCatalogService,
            TechnicalSessionHistoryService technicalSessionHistoryService, PerceptualAnalysisService perceptualAnalysisService,
            AcousticHistoryService acousticHistoryService, AcousticOverviewService acousticOverviewService) {
        this.technicalCatalogService = technicalCatalogService;
        this.technicalSessionHistoryService = technicalSessionHistoryService;
        this.perceptualAnalysisService = perceptualAnalysisService;
        this.acousticHistoryService = acousticHistoryService;
        this.acousticOverviewService = acousticOverviewService;
    }

    @GetMapping
    public List<TechnicalEstablishmentResponse> listMonitoredEstablishments() {
        return technicalCatalogService.listMonitoredEstablishments();
    }

    @GetMapping("/{establishmentId}/devices")
    public List<TechnicalDeviceResponse> listDevices(@PathVariable long establishmentId) {
        return technicalCatalogService.listDevices(establishmentId);
    }

    @GetMapping("/{establishmentId}/sessions")
    public TechnicalSessionHistoryResponse listSessions(@PathVariable long establishmentId,
            @RequestParam(required = false) Long deviceId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) MeasurementSessionStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "25") @Min(1) @Max(100) int size) {
        return technicalSessionHistoryService.findHistory(establishmentId, deviceId, from, to, status, page, size);
    }

    @GetMapping("/{establishmentId}/acoustic-history")
    public br.usp.aces.dto.AcousticHistoryResponse acousticHistory(@PathVariable long establishmentId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return acousticHistoryService.findHistory(establishmentId, from, to);
    }

    @GetMapping("/{establishmentId}/acoustic-overview")
    public br.usp.aces.dto.AcousticOverviewResponse acousticOverview(@PathVariable long establishmentId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return acousticOverviewService.overview(establishmentId, from, to);
    }

    @GetMapping("/{establishmentId}/perceptual-analysis")
    public PerceptualAnalysisResponse perceptualAnalysis(@PathVariable long establishmentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return perceptualAnalysisService.analyze(establishmentId, from, to);
    }
}
