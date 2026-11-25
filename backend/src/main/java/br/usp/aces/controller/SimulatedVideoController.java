package br.usp.aces.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import br.usp.aces.dto.AcousticOverviewResponse;
import br.usp.aces.dto.SoundEventResponse;
import br.usp.aces.dto.VideoSoundImportResponse;
import br.usp.aces.service.AcousticOverviewService;
import br.usp.aces.service.VideoSoundImportService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.format.annotation.DateTimeFormat;

/** Área administrativa isolada: seus dados não pertencem a um estabelecimento real. */
@RestController
@RequestMapping("/api/admin/simulated-video")
public class SimulatedVideoController {
    private final VideoSoundImportService videoSoundImportService;
    private final AcousticOverviewService acousticOverviewService;

    public SimulatedVideoController(VideoSoundImportService videoSoundImportService, AcousticOverviewService acousticOverviewService) {
        this.videoSoundImportService = videoSoundImportService;
        this.acousticOverviewService = acousticOverviewService;
    }

    @PostMapping(consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public VideoSoundImportResponse importVideo(@RequestParam("video") MultipartFile video) {
        if (video.isEmpty()) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione um vídeo com áudio.");
        if (video.getSize() > 100L * 1024 * 1024) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "O vídeo deve ter no máximo 100 MB.");
        try {
            Path temporaryVideo = Files.createTempFile("aces-yamnet-video-", ".upload");
            video.transferTo(temporaryVideo);
            long sessionId = videoSoundImportService.submit(temporaryVideo);
            return new VideoSoundImportResponse("PROCESSING", "Vídeo recebido. Os dashboards de simulação serão preenchidos em segundo plano e o arquivo não será armazenado.", sessionId);
        } catch (IOException exception) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST, "Não foi possível ler o vídeo enviado.", exception);
        }
    }

    @GetMapping("/events")
    public List<SoundEventResponse> events() { return videoSoundImportService.listForAdmin(); }

    @GetMapping("/overview")
    public AcousticOverviewResponse overview(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return acousticOverviewService.overview(videoSoundImportService.simulationEnvironmentId(), from, to);
    }
}
