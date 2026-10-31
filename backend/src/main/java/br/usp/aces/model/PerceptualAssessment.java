package br.usp.aces.model;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "place_review_perceptions")
public class PerceptualAssessment {
    public static final String QUESTIONNAIRE_VERSION = "v1";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "review_id", nullable = false, unique = true)
    private PlaceReview review;

    @Column(nullable = false, length = 20)
    private String questionnaireVersion;

    @Column(nullable = false)
    private int intensityComfortRating;

    @Column(nullable = false)
    private int soundPredictabilityRating;

    @Column(nullable = false)
    private int repetitiveSoundComfortRating;

    @Column(nullable = false)
    private int conversationEaseRating;

    private LocalDate visitDate;
    private Instant researchConsentAt;

    protected PerceptualAssessment() { }

    public PerceptualAssessment(PlaceReview review, int intensityComfortRating, int soundPredictabilityRating,
            int repetitiveSoundComfortRating, int conversationEaseRating, LocalDate visitDate, boolean researchConsent) {
        this.review = review;
        update(intensityComfortRating, soundPredictabilityRating, repetitiveSoundComfortRating, conversationEaseRating,
                visitDate, researchConsent);
    }

    public void update(int intensityComfortRating, int soundPredictabilityRating, int repetitiveSoundComfortRating,
            int conversationEaseRating, LocalDate visitDate, boolean researchConsent) {
        this.questionnaireVersion = QUESTIONNAIRE_VERSION;
        this.intensityComfortRating = intensityComfortRating;
        this.soundPredictabilityRating = soundPredictabilityRating;
        this.repetitiveSoundComfortRating = repetitiveSoundComfortRating;
        this.conversationEaseRating = conversationEaseRating;
        this.visitDate = visitDate;
        this.researchConsentAt = researchConsent ? Instant.now() : null;
    }

    public Long getId() { return id; }
    public PlaceReview getReview() { return review; }
    public String getQuestionnaireVersion() { return questionnaireVersion; }
    public int getIntensityComfortRating() { return intensityComfortRating; }
    public int getSoundPredictabilityRating() { return soundPredictabilityRating; }
    public int getRepetitiveSoundComfortRating() { return repetitiveSoundComfortRating; }
    public int getConversationEaseRating() { return conversationEaseRating; }
    public LocalDate getVisitDate() { return visitDate; }
    public Instant getResearchConsentAt() { return researchConsentAt; }
}
