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

@Entity
@Table(name = "measurement_sessions")
public class MeasurementSession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "device_id", nullable = false)
    private Device device;

    @Column(nullable = false)
    private Instant startedAt;

    private Instant endedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MeasurementSessionStatus status;

    @Column(nullable = false)
    private int sampleRateHz;

    @Column(nullable = false)
    private int bitsPerSample;

    @Column(nullable = false)
    private int channels;

    protected MeasurementSession() { }

    public MeasurementSession(Device device, Instant startedAt, int sampleRateHz, int bitsPerSample, int channels) {
        this.device = device;
        this.startedAt = startedAt;
        this.sampleRateHz = sampleRateHz;
        this.bitsPerSample = bitsPerSample;
        this.channels = channels;
        this.status = MeasurementSessionStatus.ACTIVE;
    }

    public void complete(Instant completedAt) {
        this.endedAt = completedAt;
        this.status = MeasurementSessionStatus.COMPLETED;
    }

    public Long getId() { return id; }
    public Device getDevice() { return device; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
    public MeasurementSessionStatus getStatus() { return status; }
    public int getSampleRateHz() { return sampleRateHz; }
    public int getBitsPerSample() { return bitsPerSample; }
    public int getChannels() { return channels; }
}
