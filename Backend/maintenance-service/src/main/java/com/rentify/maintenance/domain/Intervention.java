package com.rentify.maintenance.domain;

import jakarta.persistence.*;
import java.time.*;

/** Intervention de maintenance sur un véhicule, réalisée par un technicien. */
@Entity
@Table(name = "interventions")
public class Intervention {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long vehiculeId;

    @Column(nullable = false)
    private Long technicienId;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private LocalDate dateDebut;

    @Column(nullable = false)
    private LocalDate dateFin;

    @Column
    private Double cout;

    @Enumerated(EnumType.STRING)
    @Column
    private StatutIntervention statut = StatutIntervention.PLANIFIEE;

    public Intervention() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getVehiculeId() { return vehiculeId; }
    public void setVehiculeId(Long vehiculeId) { this.vehiculeId = vehiculeId; }
    public Long getTechnicienId() { return technicienId; }
    public void setTechnicienId(Long technicienId) { this.technicienId = technicienId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }
    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }
    public Double getCout() { return cout; }
    public void setCout(Double cout) { this.cout = cout; }
    public StatutIntervention getStatut() { return statut; }
    public void setStatut(StatutIntervention statut) { this.statut = statut; }
}
