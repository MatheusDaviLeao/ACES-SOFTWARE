package br.usp.aces.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "acoustic_windows", uniqueConstraints = @UniqueConstraint(columnNames = {"session_id", "sequence_number"}))
public class AcousticWindow {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private MeasurementSession session;

    @Column(name = "sequence_number", nullable = false)
    private long sequence;

    @Column(nullable = false)
    private Instant capturedAt;

    @Column(nullable = false)
    private double durationMs;

    @Column(nullable = false)
    private int sampleCount;

    @Column(nullable = false)
    private double rms;

    private Double rmsDbfs;

    @Column(nullable = false)
    private double peak;

    private Double peakDbfs;

    @Column(nullable = false)
    private double lowBandPower;

    @Column(nullable = false)
    private double midBandPower;

    @Column(nullable = false)
    private double highBandPower;

    @Column(nullable = false)
    private double veryHighBandPower;

    @Column(nullable = false)
    private double dominantFrequencyHz;

    @Column(nullable = false)
    private boolean abruptEvent;

    @Column(nullable = false, length = 500)
    private String tonalPeakFrequenciesHz;

    @Column(nullable = false, length = 1000)
    private String tonalPeakData;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MeasurementQuality quality;

    @Column(nullable = false)
    private boolean calibrated;

    @Column(nullable = false)
    private boolean synthetic;

    protected AcousticWindow() { }

    public AcousticWindow(MeasurementSession session, long sequence, Instant capturedAt, double durationMs,
            int sampleCount, double rms, Double rmsDbfs, double peak, Double peakDbfs,
            double lowBandPower, double midBandPower, double highBandPower, double veryHighBandPower,
            double dominantFrequencyHz, boolean abruptEvent, String tonalPeakFrequenciesHz, String tonalPeakData, MeasurementQuality quality,
            boolean calibrated, boolean synthetic) {
        this.session = session;
        this.sequence = sequence;
        this.capturedAt = capturedAt;
        this.durationMs = durationMs;
        this.sampleCount = sampleCount;
        this.rms = rms;
        this.rmsDbfs = rmsDbfs;
        this.peak = peak;
        this.peakDbfs = peakDbfs;
        this.lowBandPower = lowBandPower;
        this.midBandPower = midBandPower;
        this.highBandPower = highBandPower;
        this.veryHighBandPower = veryHighBandPower;
        this.dominantFrequencyHz = dominantFrequencyHz;
        this.abruptEvent = abruptEvent;
        this.tonalPeakFrequenciesHz = tonalPeakFrequenciesHz;
        this.tonalPeakData = tonalPeakData;
        this.quality = quality;
        this.calibrated = calibrated;
        this.synthetic = synthetic;
    }

    public Long getId() { return id; }
    public MeasurementSession getSession() { return session; }
    public long getSequence() { return sequence; }
    public Instant getCapturedAt() { return capturedAt; }
    public double getDurationMs() { return durationMs; }
    public int getSampleCount() { return sampleCount; }
    public double getRms() { return rms; }
    public Double getRmsDbfs() { return rmsDbfs; }
    public double getPeak() { return peak; }
    public Double getPeakDbfs() { return peakDbfs; }
    public double getLowBandPower() { return lowBandPower; }
    public double getMidBandPower() { return midBandPower; }
    public double getHighBandPower() { return highBandPower; }
    public double getVeryHighBandPower() { return veryHighBandPower; }
    public double getDominantFrequencyHz() { return dominantFrequencyHz; }
    public boolean isAbruptEvent() { return abruptEvent; }
    public String getTonalPeakFrequenciesHz() { return tonalPeakFrequenciesHz; }
    public String getTonalPeakData() { return tonalPeakData; }
    public MeasurementQuality getQuality() { return quality; }
    public boolean isCalibrated() { return calibrated; }
    public boolean isSynthetic() { return synthetic; }
}
