package br.usp.aces.controller;

import br.usp.aces.dto.CreateEstablishmentRequest;
import br.usp.aces.dto.EstablishmentImageResponse;
import br.usp.aces.dto.EstablishmentSummaryResponse;
import br.usp.aces.dto.UpdateEstablishmentDescriptionRequest;
import br.usp.aces.service.PlaceService;
import br.usp.aces.service.VideoSoundImportService;
import br.usp.aces.service.RealtimeSoundEventService;
import br.usp.aces.dto.SoundEventResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/admin/establishments")
public class AdminEstablishmentController {
    private final PlaceService placeService;
    private final VideoSoundImportService videoSoundImportService;
    private final RealtimeSoundEventService realtimeSoundEventService;

    public AdminEstablishmentController(PlaceService placeService, VideoSoundImportService videoSoundImportService,
            RealtimeSoundEventService realtimeSoundEventService) {
        this.placeService = placeService;
        this.videoSoundImportService = videoSoundImportService;
        this.realtimeSoundEventService = realtimeSoundEventService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EstablishmentSummaryResponse create(@Valid @RequestBody CreateEstablishmentRequest request) {
        return placeService.createEstablishment(request);
    }

    @PatchMapping("/{establishmentId}")
    public EstablishmentSummaryResponse updateDescription(@PathVariable long establishmentId,
            @Valid @RequestBody UpdateEstablishmentDescriptionRequest request) {
        return placeService.updateEstablishmentDescription(establishmentId, request);
    }

    @PostMapping(path = "/{establishmentId}/images", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    public EstablishmentImageResponse addImage(@PathVariable long establishmentId, @RequestPart("image") MultipartFile image) {
        return placeService.addEstablishmentImage(establishmentId, image);
    }

    @DeleteMapping("/{establishmentId}/images/{imageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeImage(@PathVariable long establishmentId, @PathVariable long imageId) {
        placeService.removeEstablishmentImage(establishmentId, imageId);
    }

    @DeleteMapping("/{establishmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long establishmentId) {
        placeService.deleteEstablishment(establishmentId);
    }

    /** Eventos pertencem à sessão exata para não misturar capturas antigas do local. */
    @GetMapping("/sessions/{sessionId}/sound-events")
    public List<SoundEventResponse> soundEventsForSession(@PathVariable long sessionId) {
        return java.util.stream.Stream.concat(videoSoundImportService.listForAdminSession(sessionId).stream(),
                realtimeSoundEventService.activeEventsForSession(sessionId).stream())
                .sorted(java.util.Comparator.comparing(SoundEventResponse::startedAt).reversed()).toList();
    }

    @GetMapping("/sound-classifiers")
    public java.util.Map<String, Boolean> classifierStatus() {
        return realtimeSoundEventService.classifierStatus();
    }

    @GetMapping("/{establishmentId}/sound-events")
    public List<SoundEventResponse> soundEventsForPeriod(@PathVariable long establishmentId,
            @RequestParam Instant from, @RequestParam Instant to) {
        return videoSoundImportService.listForAdminPeriod(establishmentId, from, to);
    }

}
