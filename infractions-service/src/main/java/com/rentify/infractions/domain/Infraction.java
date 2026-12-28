package com.rentify.infractions.domain;

import jakarta.persistence.*;
import java.time.*;

/** Infraction (radar, stationnement...) relevée sur un véhicule. */
@Entity
@Table(name = "infractions")
public class Infraction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String immatriculation;

    @Column(nullable = false)
    private LocalDateTime dateHeure;

    @Column(nullable = false)
    private String lieu;

    @Column(nullable = false)
    private Double montant;

    @Enumerated(EnumType.STRING)
    @Column
    private StatutInfraction statut = StatutInfraction.NOUVELLE;

    public Infraction() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getImmatriculation() { return immatriculation; }
    public void setImmatriculation(String immatriculation) { this.immatriculation = immatriculation; }
    public LocalDateTime getDateHeure() { return dateHeure; }
    public void setDateHeure(LocalDateTime dateHeure) { this.dateHeure = dateHeure; }
    public String getLieu() { return lieu; }
    public void setLieu(String lieu) { this.lieu = lieu; }
    public Double getMontant() { return montant; }
    public void setMontant(Double montant) { this.montant = montant; }
    public StatutInfraction getStatut() { return statut; }
    public void setStatut(StatutInfraction statut) { this.statut = statut; }
}
