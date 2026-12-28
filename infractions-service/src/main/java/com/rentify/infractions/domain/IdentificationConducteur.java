package com.rentify.infractions.domain;

import jakarta.persistence.*;
import java.time.*;

/** Conducteur identifié pour une infraction (0 ou 1 par infraction). */
@Entity
@Table(name = "identifications_conducteur")
public class IdentificationConducteur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long infractionId;

    @Column(nullable = false)
    private Long contratId;

    @Column(nullable = false)
    private Long conducteurId;

    @Column
    private LocalDateTime dateIdentification = LocalDateTime.now();

    public IdentificationConducteur() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getInfractionId() { return infractionId; }
    public void setInfractionId(Long infractionId) { this.infractionId = infractionId; }
    public Long getContratId() { return contratId; }
    public void setContratId(Long contratId) { this.contratId = contratId; }
    public Long getConducteurId() { return conducteurId; }
    public void setConducteurId(Long conducteurId) { this.conducteurId = conducteurId; }
    public LocalDateTime getDateIdentification() { return dateIdentification; }
    public void setDateIdentification(LocalDateTime dateIdentification) { this.dateIdentification = dateIdentification; }
}
