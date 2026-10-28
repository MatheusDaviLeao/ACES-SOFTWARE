package br.usp.aces.model;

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

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeviceStatus status;

    protected Device() { }

    public Device(Establishment establishment, String hardwareVersion, DeviceStatus status) {
        this.establishment = establishment;
        this.hardwareVersion = hardwareVersion;
        this.status = status;
    }

    public Long getId() { return id; }
    public Establishment getEstablishment() { return establishment; }
    public String getHardwareVersion() { return hardwareVersion; }
    public DeviceStatus getStatus() { return status; }
}
