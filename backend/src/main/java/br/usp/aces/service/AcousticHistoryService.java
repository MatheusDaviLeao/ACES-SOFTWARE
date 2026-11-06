package br.usp.aces.service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.usp.aces.dto.AcousticHistoryPointResponse;
import br.usp.aces.dto.AcousticHistoryResponse;
import br.usp.aces.model.AcousticMinuteSummary;
import br.usp.aces.repository.AcousticMinuteSummaryRepository;
import br.usp.aces.repository.EstablishmentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AcousticHistoryService {
    private final EstablishmentRepository establishmentRepository;
    private final AcousticMinuteSummaryRepository summaryRepository;

    public AcousticHistoryService(EstablishmentRepository establishmentRepository, AcousticMinuteSummaryRepository summaryRepository) {
        this.establishmentRepository = establishmentRepository;
        this.summaryRepository = summaryRepository;
    }

    @Transactional(readOnly = true)
    public AcousticHistoryResponse findHistory(long establishmentId, Instant from, Instant to) {
        if (!establishmentRepository.existsById(establishmentId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Local não encontrado.");
        }
        if (!from.isBefore(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O início do período deve ser anterior ao fim.");
        }
        Map<Instant, HistoryAccumulator> buckets = new LinkedHashMap<>();
        for (AcousticMinuteSummary summary : summaryRepository
                .findByEstablishmentIdAndBucketStartedAtGreaterThanEqualAndBucketStartedAtLessThanOrderByBucketStartedAtAsc(
                        establishmentId, from, to)) {
            buckets.computeIfAbsent(summary.getBucketStartedAt(), HistoryAccumulator::new).add(summary);
        }
        return new AcousticHistoryResponse(from, to, buckets.values().stream().map(HistoryAccumulator::toResponse).toList());
    }

    private static final class HistoryAccumulator {
        private final Instant startedAt;
        private int windowCount;
        private int validRmsCount;
        private double rmsDbfsSum;
        private Double maxPeakDbfs;
        private double lowBandPowerSum;
        private double midBandPowerSum;
        private double highBandPowerSum;
        private double veryHighBandPowerSum;
        private int abruptEventCount;

        private HistoryAccumulator(Instant startedAt) { this.startedAt = startedAt; }
        private void add(AcousticMinuteSummary summary) {
            windowCount += summary.getWindowCount();
            validRmsCount += summary.getValidRmsCount();
            rmsDbfsSum += summary.getRmsDbfsSum();
            if (summary.getMaxPeakDbfs() != null && (maxPeakDbfs == null || summary.getMaxPeakDbfs() > maxPeakDbfs)) {
                maxPeakDbfs = summary.getMaxPeakDbfs();
            }
            lowBandPowerSum += summary.getLowBandPowerSum();
            midBandPowerSum += summary.getMidBandPowerSum();
            highBandPowerSum += summary.getHighBandPowerSum();
            veryHighBandPowerSum += summary.getVeryHighBandPowerSum();
            abruptEventCount += summary.getAbruptEventCount();
        }
        private AcousticHistoryPointResponse toResponse() {
            return new AcousticHistoryPointResponse(startedAt, windowCount,
                    validRmsCount == 0 ? null : rmsDbfsSum / validRmsCount, maxPeakDbfs,
                    windowCount == 0 ? 0 : lowBandPowerSum / windowCount,
                    windowCount == 0 ? 0 : midBandPowerSum / windowCount,
                    windowCount == 0 ? 0 : highBandPowerSum / windowCount,
                    windowCount == 0 ? 0 : veryHighBandPowerSum / windowCount, abruptEventCount);
        }
    }
}
