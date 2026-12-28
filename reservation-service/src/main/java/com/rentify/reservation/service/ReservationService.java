package com.rentify.reservation.service;

import com.rentify.reservation.client.DisponibiliteResponse;
import com.rentify.reservation.client.FlotteClient;
import com.rentify.reservation.client.UtilisateurClient;
import com.rentify.reservation.client.UtilisateurResponse;
import com.rentify.reservation.exception.ClientIntrouvableException;
import com.rentify.reservation.exception.FlotteIndisponibleException;
import feign.FeignException;
import com.rentify.reservation.domain.Reservation;
import com.rentify.reservation.domain.StatutReservation;
import com.rentify.reservation.dto.EstimationResponse;
import com.rentify.reservation.dto.ModifierDatesRequest;
import com.rentify.reservation.dto.ReservationRequest;
import com.rentify.reservation.event.ReservationEventPublisher;
import com.rentify.reservation.exception.ConflitReservationException;
import com.rentify.reservation.exception.ReservationIntrouvableException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Cas d'usage du contexte Réservation. */
@Service
public class ReservationService {

    /** Identifiant "vide" utilisé quand il n'y a aucune réservation à exclure du contrôle. */
    private static final Long AUCUN = -1L;   // aucun id exclu

    private final com.rentify.reservation.repository.ReservationRepository repository;
    private final FlotteClient flotteClient;
    private final UtilisateurClient utilisateurClient;
    private final ReservationEventPublisher publisher;

    public ReservationService(com.rentify.reservation.repository.ReservationRepository repository,
                              FlotteClient flotteClient,
                              UtilisateurClient utilisateurClient,
                              ReservationEventPublisher publisher) {
        this.repository = repository;
        this.flotteClient = flotteClient;
        this.utilisateurClient = utilisateurClient;
        this.publisher = publisher;
    }

    /** POST : crée et confirme une réservation (201 / 400 / 409). */
    @Transactional
    public Reservation creer(ReservationRequest req) {
        Reservation.verifierDates(req.dateDebut(), req.dateFin());          // 400
        verifierClient(req.clientId());                                      // 404 / 409 / 503
        double prix = verifierDisponibiliteEtPrix(req.vehiculeId(), req.dateDebut(), req.dateFin(), AUCUN);

        Reservation r = new Reservation(req.clientId(), req.vehiculeId(),
                req.dateDebut(), req.dateFin(), calculerMontant(prix, req.dateDebut(), req.dateFin()));
        r.confirmer();
        Reservation saved = repository.save(r);
        publisher.reservationConfirmee(saved);
        return saved;
    }

    /** GET : lecture (200 / 404). */
    @Transactional(readOnly = true)
    public Reservation trouver(Long id) {
        return repository.findById(id).orElseThrow(() -> new ReservationIntrouvableException(id));
    }

    @Transactional(readOnly = true)
    public List<Reservation> lister() {
        return repository.findAll();
    }

    /** PUT : modifie les dates (200 / 400 / 409). */
    @Transactional
    public Reservation modifierDates(Long id, ModifierDatesRequest req) {
        Reservation r = trouver(id);
        Reservation.verifierDates(req.dateDebut(), req.dateFin());
        double prix = verifierDisponibiliteEtPrix(r.getVehiculeId(), req.dateDebut(), req.dateFin(), r.getId());
        r.modifierDates(req.dateDebut(), req.dateFin(), calculerMontant(prix, req.dateDebut(), req.dateFin()));
        Reservation saved = repository.save(r);
        publisher.reservationConfirmee(saved);   // Flotte met à jour son calendrier d'indisponibilité
        return saved;
    }

    /** DELETE : annule (204 / 404 / 409). */
    @Transactional
    public void annuler(Long id) {
        Reservation r = trouver(id);
        r.annuler();
        publisher.reservationAnnulee(repository.save(r));
    }

    /** Réaction à UtilisateurDesactive : annule toutes les réservations futures du client. */
    @Transactional
    public void annulerReservationsFutures(Long clientId) {
        List<Reservation> futures = repository.findByClientIdAndStatutAndDateDebutAfter(
                clientId, StatutReservation.CONFIRMEE, LocalDate.now());
        for (Reservation r : futures) {
            r.annuler();
            publisher.reservationAnnulee(repository.save(r));
        }
    }

    // ---------- méthodes privées ----------

    /**
     * 1) conflit avec une autre réservation locale => 409
     * 2) appel Flotte (timeout/indisponible => exception 503, rien n'est enregistré)
     * 3) véhicule indisponible selon Flotte => 409
     * Retourne le prix journalier.
     */
    private double verifierDisponibiliteEtPrix(Long vehiculeId, LocalDate debut, LocalDate fin, Long exclu) {
        if (repository.existeChevauchement(vehiculeId, StatutReservation.CONFIRMEE, debut, fin, exclu)) {
            throw new ConflitReservationException("Le véhicule est déjà réservé sur cette période");
        }
        DisponibiliteResponse dispo = flotteClient.verifierDisponibilite(vehiculeId, debut, fin);
        if (dispo == null || !dispo.disponible()) {
            throw new ConflitReservationException("Le véhicule n'est pas disponible sur cette période");
        }
        return dispo.prixJournalier();
    }

    /** Montant estimé = nombre de jours x prix journalier, moins la remise longue durée. */
    private double calculerMontant(double prixJournalier, LocalDate debut, LocalDate fin) {
        long jours = ChronoUnit.DAYS.between(debut, fin);
        return arrondir(jours * prixJournalier * (100 - tauxRemise(jours)) / 100.0);
    }

    /** POINT D'EXCELLENCE - prix dynamique : 10 % dès 7 jours, 15 % dès 14 jours, 20 % dès 30 jours. */
    static int tauxRemise(long jours) {
        if (jours >= 30) {
            return 20;
        }
        if (jours >= 14) {
            return 15;
        }
        return jours >= 7 ? 10 : 0;
    }

    private static double arrondir(double montant) {
        return Math.round(montant * 100.0) / 100.0;   // 2 décimales
    }

    /**
     * GET /estimation : calcule le prix d'une location sans créer de réservation
     * (400 dates invalides, 503 si Flotte est indisponible).
     */
    @Transactional(readOnly = true)
    public EstimationResponse estimer(Long vehiculeId, LocalDate debut, LocalDate fin) {
        Reservation.verifierDates(debut, fin);
        DisponibiliteResponse dispo = flotteClient.verifierDisponibilite(vehiculeId, debut, fin);
        long jours = ChronoUnit.DAYS.between(debut, fin);
        double prix = dispo == null ? 0.0 : dispo.prixJournalier();
        double brut = arrondir(jours * prix);
        int taux = tauxRemise(jours);
        double remise = arrondir(brut * taux / 100.0);
        boolean libre = dispo != null && dispo.disponible()
                && !repository.existeChevauchement(vehiculeId, StatutReservation.CONFIRMEE, debut, fin, AUCUN);
        return new EstimationResponse(jours, prix, brut, taux, remise, arrondir(brut - remise), libre);
    }

    /** Appel RÉEL au service Utilisateurs : le client doit exister et être actif. */
    private void verifierClient(Long clientId) {
        UtilisateurResponse u;
        try {
            u = utilisateurClient.trouver(clientId);
        } catch (FeignException.NotFound e) {
            throw new ClientIntrouvableException(clientId);                  // 404
        } catch (FeignException e) {
            throw new FlotteIndisponibleException("Service Utilisateurs indisponible, réessayer plus tard");   // 503
        }
        if (!Boolean.TRUE.equals(u.actif())) {
            throw new ConflitReservationException("Le compte du client " + clientId + " est désactivé");        // 409
        }
    }
}
