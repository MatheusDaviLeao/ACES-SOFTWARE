package br.usp.aces.service;

import java.util.List;
import java.util.function.ToIntFunction;

import br.usp.aces.dto.PerceptualDimensionSummaryResponse;
import br.usp.aces.dto.PerceptualSummaryResponse;
import br.usp.aces.model.PerceptualAssessment;

final class PerceptualSummaryFactory {
    static final int MINIMUM_PUBLIC_SAMPLE = 5;

    private PerceptualSummaryFactory() { }

    static PerceptualSummaryResponse summarize(List<PerceptualAssessment> assessments) {
        if (assessments.size() < MINIMUM_PUBLIC_SAMPLE) {
            return new PerceptualSummaryResponse(false, assessments.size(), null, null, null, null);
        }
        return new PerceptualSummaryResponse(true, assessments.size(),
                average(assessments, PerceptualAssessment::getIntensityComfortRating),
                average(assessments, PerceptualAssessment::getSoundPredictabilityRating),
                average(assessments, PerceptualAssessment::getRepetitiveSoundComfortRating),
                average(assessments, PerceptualAssessment::getConversationEaseRating));
    }

    private static PerceptualDimensionSummaryResponse average(List<PerceptualAssessment> assessments,
            ToIntFunction<PerceptualAssessment> getter) {
        return new PerceptualDimensionSummaryResponse(assessments.stream().mapToInt(getter).average().orElseThrow());
    }
}
