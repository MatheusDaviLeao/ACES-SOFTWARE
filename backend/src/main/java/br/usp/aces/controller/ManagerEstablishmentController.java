package br.usp.aces.controller;

import br.usp.aces.dto.EstablishmentDetailsResponse;
import br.usp.aces.dto.EstablishmentImageResponse;
import br.usp.aces.dto.UpdateManagedEstablishmentRequest;
import br.usp.aces.service.PlaceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/manager/establishment")
public class ManagerEstablishmentController {
    private final PlaceService placeService;

    public ManagerEstablishmentController(PlaceService placeService) {
        this.placeService = placeService;
    }

    @GetMapping
    public EstablishmentDetailsResponse get(@AuthenticationPrincipal Jwt jwt) {
        return placeService.getManagedEstablishment(Long.parseLong(jwt.getSubject()));
    }

    @PatchMapping
    public EstablishmentDetailsResponse updateDescription(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateManagedEstablishmentRequest request) {
        return placeService.updateManagedDescription(Long.parseLong(jwt.getSubject()), request);
    }

    @PostMapping(path = "/images", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    public EstablishmentImageResponse addImage(@AuthenticationPrincipal Jwt jwt, @RequestPart("image") MultipartFile image) {
        return placeService.addManagedImage(Long.parseLong(jwt.getSubject()), image);
    }

    @DeleteMapping("/images/{imageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeImage(@AuthenticationPrincipal Jwt jwt, @PathVariable long imageId) {
        placeService.removeManagedImage(Long.parseLong(jwt.getSubject()), imageId);
    }
}
