package com.rentify.maintenance.service;

import com.rentify.maintenance.domain.*;
import com.rentify.maintenance.dto.*;
import com.rentify.maintenance.exception.*;
import com.rentify.maintenance.repository.*;
import com.rentify.maintenance.client.*;
import com.rentify.maintenance.event.EvenementPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

/** Logique métier : Intervention de maintenance sur un véhicule, réalisée par un technicien. */
@Service
public class InterventionService {

    private final InterventionRepository repository;
    private final FlotteClient flotteClient;
    private final UtilisateurClient utilisateurClient;
    private final EvenementPublisher publisher;   // événements RabbitMQ -> emails

    public InterventionService(InterventionRepository repository, FlotteClient flotteClient, UtilisateurClient utilisateurClient, EvenementPublisher publisher) {
        this.publisher = publisher;
        this.repository = repository;
        this.flotteClient = flotteClient;
        this.utilisateurClient = utilisateurClient;
    }

    @Transactional(readOnly = true)
    public List<Intervention> lister() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Intervention trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Intervention introuvable : " + id));
    }


    @Transactional
    public Intervention creer(InterventionRequest req) {
        verifier(req, null);
        Intervention e = new Intervention();
        appliquer(e, req);
        verifierReferences(req);
        Intervention saved = repository.save(e);
        // Le véhicule devient indisponible dans Flotte pendant l'intervention (période liée par sourceId)
        AppelDistant.appelerSansResultat("flotte-service", "Période d'indisponibilité",
                () -> flotteClient.creerPeriode(new PeriodeRequest(saved.getVehiculeId(), saved.getDateDebut(),
                        saved.getDateFin(), "Maintenance : " + saved.getType(), saved.getId())));
        // Email au technicien : une intervention lui est confiée
        publisher.publier("intervention.planifiee", EvenementPublisher.donnees(
                "interventionId", saved.getId(), "vehiculeId", saved.getVehiculeId(),
                "technicienId", saved.getTechnicienId(), "typeIntervention", saved.getType(),
                "dateDebut", String.valueOf(saved.getDateDebut()), "dateFin", String.valueOf(saved.getDateFin())));
        return saved;
    }

    /** Appels RÉELS : le véhicule (Flotte) et le technicien (Utilisateurs) doivent exister. */
    private void verifierReferences(InterventionRequest req) {
        AppelDistant.appeler("flotte-service", "Véhicule", () -> flotteClient.trouver(req.vehiculeId()));
        UtilisateurDto t = AppelDistant.appeler("utilisateurs-service", "Technicien",
                () -> utilisateurClient.trouver(req.technicienId()));
        if (!Boolean.TRUE.equals(t.actif())) {
            throw new ConflictException("Le compte du technicien est désactivé");
        }
        if ("CLIENT".equals(t.role())) {
            throw new ConflictException("Un client ne peut pas être technicien (rôle AGENT ou ADMIN requis)");
        }
    }

    /** Modifie une intervention encore planifiée et déplace la période d'indisponibilité dans Flotte. */
    @Transactional
    public Intervention modifier(Long id, InterventionRequest req) {
        Intervention i = trouver(id);
        if (i.getStatut() != StatutIntervention.PLANIFIEE) {
            throw new ConflictException("Seule une intervention planifiée peut être modifiée");
        }
        verifier(req, i);
        verifierReferences(req);
        PeriodeRequest ancienne = periode(i);
        AppelDistant.appelerSansResultat("flotte-service", "Période d'indisponibilité",
                () -> flotteClient.supprimerPeriode(id));
        appliquer(i, req);
        try {
            AppelDistant.appelerSansResultat("flotte-service", "Période d'indisponibilité",
                    () -> flotteClient.creerPeriode(periode(i)));
        } catch (RuntimeException e) {
            // Compensation : la base est annulée par la transaction, on remet aussi l'ancienne période
            flotteClient.creerPeriode(ancienne);
            throw e;
        }
        return repository.save(i);
    }

    /** Supprime une intervention ; si elle était planifiée, le véhicule est libéré. */
    @Transactional
    public void supprimer(Long id) {
        Intervention i = trouver(id);
        if (i.getStatut() == StatutIntervention.PLANIFIEE) {
            AppelDistant.appelerSansResultat("flotte-service", "Période d'indisponibilité",
                    () -> flotteClient.supprimerPeriode(id));
        }
        repository.delete(i);
    }

    private PeriodeRequest periode(Intervention i) {
        return new PeriodeRequest(i.getVehiculeId(), i.getDateDebut(), i.getDateFin(),
                "Maintenance : " + i.getType(), i.getId());
    }

    private void appliquer(Intervention e, InterventionRequest req) {
        e.setVehiculeId(req.vehiculeId());
        e.setTechnicienId(req.technicienId());
        e.setType(req.type());
        e.setDateDebut(req.dateDebut());
        e.setDateFin(req.dateFin());
    }

    /** Règles métier (400 / 404 / 409). "courant" vaut null à la création. */
    private void verifier(InterventionRequest req, Intervention courant) {
        if (req.dateFin().isBefore(req.dateDebut())) {
            throw new BadRequestException("La date de fin doit être postérieure ou égale à la date de début");
        }
        if (repository.existeChevauchement(req.vehiculeId(), StatutIntervention.PLANIFIEE,
                req.dateDebut(), req.dateFin(), courant == null ? -1L : courant.getId())) {
            throw new ConflictException("Ce véhicule a déjà une intervention planifiée sur cette période");
        }
    }

    /** Termine l'intervention, enregistre son coût et libère le véhicule dans Flotte. */
    @Transactional
    public Intervention terminer(Long id, Double cout) {
        Intervention i = trouver(id);
        if (i.getStatut() != StatutIntervention.PLANIFIEE) {
            throw new ConflictException("Seule une intervention planifiée peut être terminée");
        }
        if (cout == null || cout < 0) {
            throw new BadRequestException("Le coût doit être positif ou nul");
        }
        i.setCout(cout);
        i.setStatut(StatutIntervention.TERMINEE);
        Intervention saved = repository.save(i);
        AppelDistant.appelerSansResultat("flotte-service", "Période d'indisponibilité",
                () -> flotteClient.supprimerPeriode(id));
        // Email au technicien : intervention terminée (coût enregistré)
        publisher.publier("maintenance.terminee", EvenementPublisher.donnees(
                "interventionId", saved.getId(), "vehiculeId", saved.getVehiculeId(),
                "technicienId", saved.getTechnicienId(), "typeIntervention", saved.getType(),
                "dateDebut", String.valueOf(saved.getDateDebut()), "dateFin", String.valueOf(saved.getDateFin()),
                "cout", saved.getCout()));
        return saved;
    }

    /** Annule une intervention planifiée et libère le véhicule dans Flotte. */
    @Transactional
    public Intervention annuler(Long id) {
        Intervention i = trouver(id);
        if (i.getStatut() != StatutIntervention.PLANIFIEE) {
            throw new ConflictException("Seule une intervention planifiée peut être annulée");
        }
        i.setStatut(StatutIntervention.ANNULEE);
        Intervention saved = repository.save(i);
        AppelDistant.appelerSansResultat("flotte-service", "Période d'indisponibilité",
                () -> flotteClient.supprimerPeriode(id));
        // Email au technicien : l'intervention est annulée
        publisher.publier("intervention.annulee", EvenementPublisher.donnees(
                "interventionId", saved.getId(), "vehiculeId", saved.getVehiculeId(),
                "technicienId", saved.getTechnicienId(), "typeIntervention", saved.getType(),
                "dateDebut", String.valueOf(saved.getDateDebut()), "dateFin", String.valueOf(saved.getDateFin())));
        return saved;
    }

    /**
     * POINT D'EXCELLENCE : statistiques de maintenance (coûts des interventions terminées, par véhicule,
     * et nombre d'interventions par statut).
     */
    @Transactional(readOnly = true)
    public StatistiquesMaintenanceResponse statistiques() {
        List<Intervention> toutes = repository.findAll();
        Map<String, Long> parStatut = new TreeMap<>();
        Map<Long, Double> coutParVehicule = new TreeMap<>();
        double total = 0;
        long terminees = 0;
        for (Intervention i : toutes) {
            parStatut.merge(String.valueOf(i.getStatut()), 1L, Long::sum);
            if (i.getStatut() == StatutIntervention.TERMINEE && i.getCout() != null) {
                total += i.getCout();
                terminees++;
                coutParVehicule.merge(i.getVehiculeId(), i.getCout(), Double::sum);
            }
        }
        Long plusCouteux = coutParVehicule.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse(null);
        double moyenne = terminees == 0 ? 0 : total / terminees;
        return new StatistiquesMaintenanceResponse(toutes.size(), parStatut, total, moyenne,
                coutParVehicule, plusCouteux);
    }
}
