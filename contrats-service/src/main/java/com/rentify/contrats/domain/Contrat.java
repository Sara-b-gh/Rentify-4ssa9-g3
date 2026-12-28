package com.rentify.contrats.domain;

import jakarta.persistence.*;
import java.time.*;

/** Contrat de location issu d'une réservation. */
@Entity
@Table(name = "contrats")
public class Contrat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long reservationId;

    @Column(nullable = false)
    private Long clientId;

    @Column(nullable = false)
    private Long vehiculeId;

    @Column(nullable = false)
    private LocalDate dateDebut;

    @Column(nullable = false)
    private LocalDate dateFin;

    @Column(nullable = false)
    private Integer kmDepart;

    @Column
    private Integer kmRetour;

    @Enumerated(EnumType.STRING)
    @Column
    private StatutContrat statut = StatutContrat.EN_COURS;

    /** Date réelle de retour du véhicule (renseignée à la clôture). */
    @Column
    private LocalDate dateRetour;

    /** Point d'excellence Contrats : frais de retard calculés à la clôture (TND). */
    @Column
    private Double fraisRetard;

    public LocalDate getDateRetour() { return dateRetour; }
    public void setDateRetour(LocalDate dateRetour) { this.dateRetour = dateRetour; }
    public Double getFraisRetard() { return fraisRetard; }
    public void setFraisRetard(Double fraisRetard) { this.fraisRetard = fraisRetard; }

    public Contrat() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getReservationId() { return reservationId; }
    public void setReservationId(Long reservationId) { this.reservationId = reservationId; }
    public Long getClientId() { return clientId; }
    public void setClientId(Long clientId) { this.clientId = clientId; }
    public Long getVehiculeId() { return vehiculeId; }
    public void setVehiculeId(Long vehiculeId) { this.vehiculeId = vehiculeId; }
    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }
    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }
    public Integer getKmDepart() { return kmDepart; }
    public void setKmDepart(Integer kmDepart) { this.kmDepart = kmDepart; }
    public Integer getKmRetour() { return kmRetour; }
    public void setKmRetour(Integer kmRetour) { this.kmRetour = kmRetour; }
    public StatutContrat getStatut() { return statut; }
    public void setStatut(StatutContrat statut) { this.statut = statut; }

    /** Le contrat est-il actif à cette date/heure ? */
    public boolean estActifA(LocalDateTime dateHeure) {
        LocalDate jour = dateHeure.toLocalDate();
        return statut == StatutContrat.EN_COURS && !jour.isBefore(dateDebut) && !jour.isAfter(dateFin);
    }
}
