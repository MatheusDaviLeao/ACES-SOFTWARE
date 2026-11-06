package br.usp.aces.controller;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import br.usp.aces.dto.SessionMeasurementsResponse;
import br.usp.aces.service.MeasurementIngestionService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/internal/sessions")
@Validated
public class SessionController {
    private final MeasurementIngestionService measurementIngestionService;

    public SessionController(MeasurementIngestionService measurementIngestionService) {
        this.measurementIngestionService = measurementIngestionService;
    }

    @GetMapping("/{sessionId}/measurements")
    public SessionMeasurementsResponse getMeasurements(@PathVariable long sessionId,
            @RequestParam(required = false) @Min(1) @Max(1_440) Integer windowMinutes) {
        Instant capturedAfter = windowMinutes == null ? null : Instant.now().minus(windowMinutes, ChronoUnit.MINUTES);
        return measurementIngestionService.getSessionMeasurements(sessionId, capturedAfter);
    }
}
