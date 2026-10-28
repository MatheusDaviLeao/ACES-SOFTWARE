package br.usp.aces.controller;

import java.time.Instant;

import br.usp.aces.dto.CreateIngestionSessionRequest;
import br.usp.aces.dto.IngestPcmWindowRequest;
import br.usp.aces.dto.MeasurementWindowResponse;
import br.usp.aces.dto.SessionMeasurementsResponse;
import br.usp.aces.service.MeasurementIngestionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Entrada HTTP inicial para blocos PCM enviados pelo dispositivo de aquisição. */
@RestController
@RequestMapping("/api/ingestion/sessions")
public class IngestionController {
    private final MeasurementIngestionService measurementIngestionService;

    public IngestionController(MeasurementIngestionService measurementIngestionService) {
        this.measurementIngestionService = measurementIngestionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SessionMeasurementsResponse createSession(@Valid @RequestBody CreateIngestionSessionRequest request) {
        return measurementIngestionService.createSession(request.deviceId(), request.startedAt());
    }

    @PostMapping("/{sessionId}/windows")
    @ResponseStatus(HttpStatus.CREATED)
    public MeasurementWindowResponse ingestWindow(@PathVariable long sessionId,
            @Valid @RequestBody IngestPcmWindowRequest request) {
        return measurementIngestionService.ingestWindow(sessionId, request);
    }

    @PostMapping("/{sessionId}/complete")
    public SessionMeasurementsResponse completeSession(@PathVariable long sessionId) {
        return measurementIngestionService.completeSession(sessionId, Instant.now());
    }
}
