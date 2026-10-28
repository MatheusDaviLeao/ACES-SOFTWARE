package br.usp.aces.controller;

import br.usp.aces.dto.AuthenticatedUserResponse;
import br.usp.aces.dto.CreateStaffUserRequest;
import br.usp.aces.dto.CreateEstablishmentRequest;
import br.usp.aces.dto.EstablishmentSummaryResponse;
import br.usp.aces.service.AuthService;
import br.usp.aces.service.PlaceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
public class AdminController {
    private final AuthService authService;
    private final PlaceService placeService;

    public AdminController(AuthService authService, PlaceService placeService) {
        this.authService = authService;
        this.placeService = placeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AuthenticatedUserResponse createStaffUser(@Valid @RequestBody CreateStaffUserRequest request) {
        return authService.createStaffUser(request);
    }

    @PostMapping("/establishments")
    @ResponseStatus(HttpStatus.CREATED)
    public EstablishmentSummaryResponse createEstablishment(@Valid @RequestBody CreateEstablishmentRequest request) {
        return placeService.createEstablishment(request);
    }
}
