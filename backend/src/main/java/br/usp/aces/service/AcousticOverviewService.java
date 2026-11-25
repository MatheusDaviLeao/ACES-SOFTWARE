package br.usp.aces.service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.usp.aces.dto.AcousticOverviewResponse;
import br.usp.aces.model.AcousticWindow;
import br.usp.aces.model.SoundEvent;
import br.usp.aces.repository.AcousticWindowRepository;
import br.usp.aces.repository.EstablishmentRepository;
import br.usp.aces.repository.SoundEventRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AcousticOverviewService {
    private static final int MAX_TIMELINE_POINTS = 180;
    private final EstablishmentRepository establishmentRepository;
    private final AcousticWindowRepository windowRepository;
    private final SoundEventRepository soundEventRepository;
    private final YamnetOnnxClassifier classifier;
    private final EfficientAtSoundService efficientAt;

    public AcousticOverviewService(EstablishmentRepository establishmentRepository, AcousticWindowRepository windowRepository,
            SoundEventRepository soundEventRepository, YamnetOnnxClassifier classifier, EfficientAtSoundService efficientAt) {
        this.establishmentRepository = establishmentRepository;
        this.windowRepository = windowRepository;
        this.soundEventRepository = soundEventRepository;
        this.classifier = classifier;
        this.efficientAt = efficientAt;
    }

    public AcousticOverviewResponse overview(long establishmentId, Instant from, Instant to) {
        if (!establishmentRepository.existsById(establishmentId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Local não encontrado.");
        if (!to.isAfter(from)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O fim do período deve ser posterior ao início.");
        if (Duration.between(from, to).compareTo(Duration.ofDays(31)) > 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione no máximo 31 dias.");
        List<AcousticWindow> windows = windowRepository
                .findBySessionDeviceEstablishmentIdAndCapturedAtGreaterThanEqualAndCapturedAtLessThanOrderByCapturedAtAsc(establishmentId, from, to);
        List<SoundEvent> events = soundEventRepository
                .findByEstablishmentIdAndStartedAtLessThanAndEndedAtGreaterThanOrderByStartedAtAsc(establishmentId, to, from);
        double covered = unionSeconds(windows, from, to);
        double requested = Duration.between(from, to).toMillis() / 1000.0;
        Double coverage = requested == 0 ? null : Math.min(1.0, covered / requested);
        Instant last = windows.isEmpty() ? null : windows.getLast().getCapturedAt();
        return new AcousticOverviewResponse(from, to, covered, coverage, last, classifier.isAvailable() || efficientAt.isAvailable(),
                categories(events, from, to), timeline(windows, from, to), markers(events, from, to));
    }

    private List<AcousticOverviewResponse.SoundCategoryResponse> categories(List<SoundEvent> events, Instant from, Instant to) {
        Map<String, List<Interval>> grouped = new LinkedHashMap<>();
        for (SoundEvent event : events) grouped.computeIfAbsent(event.getDisplayGroup(), ignored -> new ArrayList<>())
                .add(new Interval(max(event.getStartedAt(), from), min(event.getEndedAt(), to)));
        return grouped.entrySet().stream().map(entry -> {
            List<Interval> merged = merge(entry.getValue());
            return new AcousticOverviewResponse.SoundCategoryResponse(entry.getKey(), merged.stream().mapToDouble(Interval::seconds).sum(), merged.size());
        }).sorted(Comparator.comparingDouble(AcousticOverviewResponse.SoundCategoryResponse::detectedSeconds).reversed()).limit(8).toList();
    }

    private List<AcousticOverviewResponse.AcousticTimelinePointResponse> timeline(List<AcousticWindow> windows, Instant from, Instant to) {
        long seconds = Math.max(1, Duration.between(from, to).toSeconds());
        long bucketSeconds = Math.max(1, (long) Math.ceil(seconds / (double) MAX_TIMELINE_POINTS));
        Map<Instant, List<AcousticWindow>> buckets = new LinkedHashMap<>();
        for (AcousticWindow window : windows) {
            long offset = Math.max(0, Duration.between(from, window.getCapturedAt()).toSeconds());
            Instant bucket = from.plusSeconds((offset / bucketSeconds) * bucketSeconds);
            buckets.computeIfAbsent(bucket, ignored -> new ArrayList<>()).add(window);
        }
        return buckets.entrySet().stream().map(entry -> {
            List<AcousticWindow> points = entry.getValue();
            Double rms = energyAverage(points.stream().map(AcousticWindow::getRmsDbfs).filter(value -> value != null).toList());
            Double peak = points.stream().map(AcousticWindow::getPeakDbfs).filter(value -> value != null).max(Double::compareTo).orElse(null);
            return new AcousticOverviewResponse.AcousticTimelinePointResponse(entry.getKey(), rms, peak,
                    points.stream().mapToDouble(point -> point.getDurationMs() / 1000.0).sum());
        }).toList();
    }

    private List<AcousticOverviewResponse.SoundEventMarkerResponse> markers(List<SoundEvent> events, Instant from, Instant to) {
        return events.stream().map(event -> new AcousticOverviewResponse.SoundEventMarkerResponse(
                max(event.getStartedAt(), from), min(event.getEndedAt(), to), event.getClassName(),
                event.getModelVersion().startsWith("efficientat") ? "EfficientAT" : "YAMNet")).toList();
    }


    private static double unionSeconds(List<AcousticWindow> windows, Instant from, Instant to) {
        return merge(windows.stream().map(window -> new Interval(max(window.getCapturedAt(), from),
                min(window.getCapturedAt().plusMillis(Math.round(window.getDurationMs())), to))).toList())
                .stream().mapToDouble(Interval::seconds).sum();
    }
    private static List<Interval> merge(List<Interval> source) {
        List<Interval> sorted = source.stream().filter(interval -> interval.end.isAfter(interval.start))
                .sorted(Comparator.comparing(Interval::start)).toList();
        List<Interval> merged = new ArrayList<>();
        for (Interval next : sorted) {
            if (merged.isEmpty() || next.start.isAfter(merged.getLast().end)) merged.add(next);
            else merged.set(merged.size() - 1, new Interval(merged.getLast().start, max(merged.getLast().end, next.end)));
        }
        return merged;
    }
    private static Double energyAverage(List<Double> dbfs) {
        if (dbfs.isEmpty()) return null;
        double linear = dbfs.stream().mapToDouble(value -> Math.pow(10.0, value / 10.0)).average().orElse(0.0);
        return linear <= 0 ? null : 10.0 * Math.log10(linear);
    }
    private static Instant max(Instant first, Instant second) { return first.isAfter(second) ? first : second; }
    private static Instant min(Instant first, Instant second) { return first.isBefore(second) ? first : second; }
    private record Interval(Instant start, Instant end) { double seconds() { return Duration.between(start, end).toMillis() / 1000.0; } }
}
