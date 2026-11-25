package br.usp.aces.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.PreUpdate;

import java.time.Instant;

@Entity
@Table(name = "establishments")
public class Establishment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 160)
    private String name;

    @Column(length = 600)
    private String description;

    @Column(length = 240)
    private String address;

    @Column(length = 80)
    private String category;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    /** Ambiente técnico interno, nunca exibido no catálogo de locais. */
    @Column(nullable = false)
    private boolean simulationEnvironment;

    protected Establishment() { }

    public Establishment(String name) {
        this(name, null, null, null);
    }

    public Establishment(String name, String description, String address, String category) {
        this.name = name;
        this.description = description;
        this.address = address;
        this.category = category;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public static Establishment simulationEnvironment(String name) {
        Establishment establishment = new Establishment(name, "Ambiente interno para processamento de vídeos simulados.", null, null);
        establishment.simulationEnvironment = true;
        return establishment;
    }

    @PreUpdate
    void updateTimestamp() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getAddress() { return address; }
    public String getCategory() { return category; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isSimulationEnvironment() { return simulationEnvironment; }

    public void updateDescription(String description) { this.description = description; }
}
