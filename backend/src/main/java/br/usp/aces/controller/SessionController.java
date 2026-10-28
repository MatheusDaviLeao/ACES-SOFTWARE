package br.usp.aces.controller;

import br.usp.aces.dto.SessionMeasurementsResponse;
import br.usp.aces.service.MeasurementIngestionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/internal/sessions")
public class SessionController {
    private final MeasurementIngestionService measurementIngestionService;

    public SessionController(MeasurementIngestionService measurementIngestionService) {
        this.measurementIngestionService = measurementIngestionService;
    }

    @GetMapping("/{sessionId}/measurements")
    public SessionMeasurementsResponse getMeasurements(@PathVariable long sessionId) {
        return measurementIngestionService.getSessionMeasurements(sessionId);
    }
}
