package br.usp.aces.model;

import java.time.Instant;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "establishment_images")
public class EstablishmentImage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "establishment_id", nullable = false)
    private Establishment establishment;

    @Column(nullable = false, length = 40)
    private String contentType;

    @Basic(fetch = FetchType.EAGER)
    @Column(nullable = false, columnDefinition = "bytea")
    private byte[] content;

    @Column(nullable = false)
    private Instant createdAt;

    protected EstablishmentImage() { }

    public EstablishmentImage(Establishment establishment, String contentType, byte[] content) {
        this.establishment = establishment;
        this.contentType = contentType;
        this.content = content;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Establishment getEstablishment() { return establishment; }
    public String getContentType() { return contentType; }
    public byte[] getContent() { return content; }
}
