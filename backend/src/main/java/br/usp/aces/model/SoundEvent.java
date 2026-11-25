package br.usp.aces.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Evento agregado a partir de quadros consecutivos classificados pelo modelo. */
@Entity
@Table(name = "sound_events")
public class SoundEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false) @JoinColumn(name = "establishment_id", nullable = false)
    private Establishment establishment;

    @Column(name = "measurement_session_id")
    private Long measurementSessionId;

    @Column(nullable = false, length = 32)
    private String source;
    @Column(nullable = false)
    private int classIndex;
    @Column(nullable = false, length = 80)
    private String classMid;
    @Column(nullable = false, length = 160)
    private String className;
    @Column(nullable = false, length = 80)
    private String displayGroup;
    @Column(nullable = false)
    private Instant startedAt;
    @Column(nullable = false)
    private Instant endedAt;
    @Column(nullable = false)
    private double maxScore;
    @Column(nullable = false)
    private double averageScore;
    @Column(nullable = false, length = 80)
    private String modelVersion;
    @Column(nullable = false, length = 32)
    private String qualityStatus;
    @Column(nullable = false)
    private Instant createdAt;

    protected SoundEvent() { }

    public SoundEvent(Establishment establishment, String source, int classIndex, String classMid, String className,
            String displayGroup, Instant startedAt, Instant endedAt, double maxScore, double averageScore,
            String modelVersion, String qualityStatus) {
        this(establishment, null, source, classIndex, classMid, className, displayGroup, startedAt, endedAt, maxScore, averageScore, modelVersion, qualityStatus);
    }
    public SoundEvent(Establishment establishment, Long measurementSessionId, String source, int classIndex, String classMid, String className,
            String displayGroup, Instant startedAt, Instant endedAt, double maxScore, double averageScore,
            String modelVersion, String qualityStatus) {
        this.establishment = establishment; this.source = source; this.classIndex = classIndex; this.classMid = classMid;
        this.measurementSessionId = measurementSessionId;
        this.className = className; this.displayGroup = displayGroup; this.startedAt = startedAt; this.endedAt = endedAt;
        this.maxScore = maxScore; this.averageScore = averageScore; this.modelVersion = modelVersion;
        this.qualityStatus = qualityStatus; this.createdAt = Instant.now();
    }
    public Long getId() { return id; }
    public Establishment getEstablishment() { return establishment; }
    public Long getMeasurementSessionId() { return measurementSessionId; }
    public String getSource() { return source; }
    public int getClassIndex() { return classIndex; }
    public String getClassMid() { return classMid; }
    public String getClassName() { return className; }
    public String getDisplayGroup() { return displayGroup; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
    public double getMaxScore() { return maxScore; }
    public double getAverageScore() { return averageScore; }
    public String getModelVersion() { return modelVersion; }
    public String getQualityStatus() { return qualityStatus; }
}
