package br.usp.aces.controller;

import br.usp.aces.dto.CreateEstablishmentRequest;
import br.usp.aces.dto.EstablishmentSummaryResponse;
import br.usp.aces.service.PlaceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/establishments")
public class AdminEstablishmentController {
    private final PlaceService placeService;

    public AdminEstablishmentController(PlaceService placeService) {
        this.placeService = placeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EstablishmentSummaryResponse create(@Valid @RequestBody CreateEstablishmentRequest request) {
        return placeService.createEstablishment(request);
    }
}
