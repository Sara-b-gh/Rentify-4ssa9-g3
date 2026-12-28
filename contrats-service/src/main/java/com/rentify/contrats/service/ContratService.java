package com.rentify.contrats.service;

import com.rentify.contrats.domain.*;
import com.rentify.contrats.dto.*;
import com.rentify.contrats.exception.*;
import com.rentify.contrats.repository.*;
import com.rentify.contrats.client.*;
import com.rentify.contrats.event.EvenementPublisher;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

/** Logique métier : Contrat de location issu d'une réservation. */
@Service
public class ContratService {

    /** Tarif appliqué par jour de retard (modifiable : rentify.contrats.frais-retard-par-jour). */
    @Value("${rentify.contrats.frais-retard-par-jour:100}")
    private double fraisParJour = 100;

    private final ContratRepository repository;
    private final ReservationClient reservationClient;
    private final EvenementPublisher publisher;   // événements RabbitMQ -> emails

    public ContratService(ContratRepository repository, ReservationClient reservationClient,
                          EvenementPublisher publisher) {
        this.repository = repository;
        this.reservationClient = reservationClient;
        this.publisher = publisher;
    }

    @Transactional(readOnly = true)
    public List<Contrat> lister() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Contrat trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Contrat introuvable : " + id));
    }


    @Transactional
    public Contrat creer(ContratRequest req) {
        verifier(req, null);
        Contrat e = new Contrat();
        appliquer(e, req);
        // Appel RÉEL au service Réservation : le contrat reprend client, véhicule et dates de la réservation
        ReservationDto r = AppelDistant.appeler("reservation-service", "Réservation",
                () -> reservationClient.trouver(req.reservationId()));
        if (!"CONFIRMEE".equals(r.statut())) {
            throw new ConflictException("La réservation n'est pas confirmée (statut : " + r.statut() + ")");
        }
        e.setClientId(r.clientId());
        e.setVehiculeId(r.vehiculeId());
        e.setDateDebut(r.dateDebut());
        e.setDateFin(r.dateFin());
        Contrat saved = repository.save(e);
        // Email au client : contrat de location créé
        publisher.publier("contrat.cree", EvenementPublisher.donnees(
                "contratId", saved.getId(), "reservationId", saved.getReservationId(),
                "clientId", saved.getClientId(), "vehiculeId", saved.getVehiculeId(),
                "dateDebut", String.valueOf(saved.getDateDebut()), "dateFin", String.valueOf(saved.getDateFin()),
                "kmDepart", saved.getKmDepart()));
        return saved;
    }

    @Transactional
    public void supprimer(Long id) {
        repository.delete(trouver(id));
    }

    private void appliquer(Contrat e, ContratRequest req) {
        e.setReservationId(req.reservationId());
        e.setKmDepart(req.kmDepart());
    }

    /** Règles métier (400 / 404 / 409). "courant" vaut null à la création. */
    private void verifier(ContratRequest req, Contrat courant) {
        if (repository.existsByReservationId(req.reservationId())) {
            throw new ConflictException("Un contrat existe déjà pour la réservation " + req.reservationId());
        }
    }

    /** Clôture : enregistre le kilométrage de retour. */
    @Transactional
    public Contrat cloturer(Long id, Integer kmRetour) {
        return cloturer(id, kmRetour, null);        // sans date : retour aujourd'hui
    }

    /** Clôture avec la date réelle de retour ; chaque jour après la date de fin est facturé. */
    @Transactional
    public Contrat cloturer(Long id, Integer kmRetour, LocalDate dateRetour) {
        Contrat c = trouver(id);
        if (c.getStatut() != StatutContrat.EN_COURS) {
            throw new ConflictException("Le contrat est déjà clôturé");
        }
        if (kmRetour == null || kmRetour < c.getKmDepart()) {
            throw new BadRequestException("Le kilométrage de retour doit être supérieur ou égal au kilométrage de départ");
        }
        if (dateRetour != null && c.getDateDebut() != null && dateRetour.isBefore(c.getDateDebut())) {
            throw new BadRequestException("La date de retour ne peut pas précéder le début du contrat");
        }
        LocalDate retour = dateRetour != null ? dateRetour : LocalDate.now();
        long joursRetard = c.getDateFin() == null ? 0 : Math.max(0, ChronoUnit.DAYS.between(c.getDateFin(), retour));
        c.setDateRetour(retour);
        c.setFraisRetard(joursRetard * fraisParJour);
        c.setKmRetour(kmRetour);
        c.setStatut(StatutContrat.CLOTURE);
        Contrat saved = repository.save(c);
        // Email au client : récapitulatif de fin de location
        publisher.publier("contrat.cloture", EvenementPublisher.donnees(
                "contratId", saved.getId(), "clientId", saved.getClientId(), "vehiculeId", saved.getVehiculeId(),
                "dateDebut", String.valueOf(saved.getDateDebut()), "dateFin", String.valueOf(saved.getDateFin()),
                "kmDepart", saved.getKmDepart(), "kmRetour", saved.getKmRetour(),
                "distance", saved.getKmRetour() - saved.getKmDepart()));
        return saved;
    }

    /** Contrat couvrant ce véhicule à cette date/heure (utilisé par le service Infractions). */
    @Transactional(readOnly = true)
    public Contrat contratPour(Long vehiculeId, LocalDateTime dateHeure) {
        LocalDate jour = dateHeure.toLocalDate();
        return repository.findByVehiculeIdAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(vehiculeId, jour, jour)
                .stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Aucun contrat pour le véhicule " + vehiculeId + " à cette date"));
    }
}
