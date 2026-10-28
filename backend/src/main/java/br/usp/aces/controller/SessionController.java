package br.usp.aces.controller;

import br.usp.aces.dto.SessionMeasurementsResponse;
import br.usp.aces.service.DemoMeasurementService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {
    private final DemoMeasurementService demoMeasurementService;

    public SessionController(DemoMeasurementService demoMeasurementService) {
        this.demoMeasurementService = demoMeasurementService;
    }

    @GetMapping("/{sessionId}/measurements")
    public SessionMeasurementsResponse getMeasurements(@PathVariable long sessionId) {
        return demoMeasurementService.getSessionMeasurements(sessionId);
    }
}
