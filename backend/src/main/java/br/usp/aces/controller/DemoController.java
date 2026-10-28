package br.usp.aces.controller;

import br.usp.aces.dto.SessionMeasurementsResponse;
import br.usp.aces.dto.DemoSessionRequest;
import br.usp.aces.service.DemoMeasurementService;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint experimental, presente somente no perfil local de desenvolvimento. */
@Profile("dev")
@RestController
@RequestMapping("/api/dev/demo")
public class DemoController {
    private final DemoMeasurementService demoMeasurementService;

    public DemoController(DemoMeasurementService demoMeasurementService) {
        this.demoMeasurementService = demoMeasurementService;
    }

    @PostMapping("/sessions")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public SessionMeasurementsResponse createSession(@Valid @RequestBody(required = false) DemoSessionRequest request) {
        return demoMeasurementService.createDemoSession(request);
    }
}
