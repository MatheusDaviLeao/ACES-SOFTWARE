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
@Table(name = "devices")
public class Device {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "establishment_id", nullable = false)
    private Establishment establishment;

    @Column(nullable = false, length = 80)
    private String hardwareVersion;

    @Column(nullable = false, length = 100)
    private String displayName;

    @Column(nullable = false, unique = true, length = 8)
    private String deviceCode;

    private Instant lastMeasurementAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeviceStatus status;

    protected Device() { }

    public Device(Establishment establishment, String displayName, String hardwareVersion, DeviceStatus status, String deviceCode) {
        this.establishment = establishment;
        this.displayName = displayName;
        this.hardwareVersion = hardwareVersion;
        this.status = status;
        this.deviceCode = deviceCode;
    }

    public void recordMeasurementAt(Instant measuredAt) {
        if (lastMeasurementAt == null || measuredAt.isAfter(lastMeasurementAt)) lastMeasurementAt = measuredAt;
    }

    public void updateConfiguration(Establishment establishment, String displayName, String hardwareVersion, DeviceStatus status) {
        this.establishment = establishment;
        this.displayName = displayName;
        this.hardwareVersion = hardwareVersion;
        this.status = status;
    }

    public Long getId() { return id; }
    public Establishment getEstablishment() { return establishment; }
    public String getDisplayName() { return displayName; }
    public String getDeviceCode() { return deviceCode; }
    public String getHardwareVersion() { return hardwareVersion; }
    public DeviceStatus getStatus() { return status; }
    public Instant getLastMeasurementAt() { return lastMeasurementAt; }
}
