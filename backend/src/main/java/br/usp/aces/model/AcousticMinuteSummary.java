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
import jakarta.persistence.UniqueConstraint;

/** Agregado de um minuto que abastece o histórico sem transferir todas as janelas brutas. */
@Entity
@Table(name = "acoustic_minute_summaries", uniqueConstraints = @UniqueConstraint(columnNames = {"session_id", "bucket_started_at"}))
public class AcousticMinuteSummary {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false) @JoinColumn(name = "establishment_id", nullable = false)
    private Establishment establishment;

    @ManyToOne(optional = false) @JoinColumn(name = "session_id", nullable = false)
    private MeasurementSession session;

    @Column(nullable = false)
    private Instant bucketStartedAt;
    @Column(nullable = false)
    private int windowCount;
    @Column(nullable = false)
    private int validRmsCount;
    @Column(nullable = false)
    private double rmsDbfsSum;
    private Double maxPeakDbfs;
    @Column(nullable = false)
    private double lowBandPowerSum;
    @Column(nullable = false)
    private double midBandPowerSum;
    @Column(nullable = false)
    private double highBandPowerSum;
    @Column(nullable = false)
    private double veryHighBandPowerSum;
    @Column(nullable = false)
    private int abruptEventCount;

    protected AcousticMinuteSummary() { }

    public AcousticMinuteSummary(AcousticWindow window, Instant bucketStartedAt) {
        this.establishment = window.getSession().getDevice().getEstablishment();
        this.session = window.getSession();
        this.bucketStartedAt = bucketStartedAt;
        addWindow(window);
    }

    public void addWindow(AcousticWindow window) {
        windowCount++;
        if (window.getRmsDbfs() != null) {
            validRmsCount++;
            rmsDbfsSum += window.getRmsDbfs();
        }
        if (window.getPeakDbfs() != null && (maxPeakDbfs == null || window.getPeakDbfs() > maxPeakDbfs)) {
            maxPeakDbfs = window.getPeakDbfs();
        }
        lowBandPowerSum += window.getLowBandPower();
        midBandPowerSum += window.getMidBandPower();
        highBandPowerSum += window.getHighBandPower();
        veryHighBandPowerSum += window.getVeryHighBandPower();
        if (window.isAbruptEvent()) abruptEventCount++;
    }

    public Instant getBucketStartedAt() { return bucketStartedAt; }
    public int getWindowCount() { return windowCount; }
    public int getValidRmsCount() { return validRmsCount; }
    public double getRmsDbfsSum() { return rmsDbfsSum; }
    public Double getMaxPeakDbfs() { return maxPeakDbfs; }
    public double getLowBandPowerSum() { return lowBandPowerSum; }
    public double getMidBandPowerSum() { return midBandPowerSum; }
    public double getHighBandPowerSum() { return highBandPowerSum; }
    public double getVeryHighBandPowerSum() { return veryHighBandPowerSum; }
    public int getAbruptEventCount() { return abruptEventCount; }
}
