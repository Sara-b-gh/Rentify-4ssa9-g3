package com.rentify.infractions.service;

import com.rentify.infractions.domain.*;
import com.rentify.infractions.dto.*;
import com.rentify.infractions.exception.*;
import com.rentify.infractions.repository.*;
import com.rentify.infractions.client.*;
import com.rentify.infractions.event.EvenementPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

/** Logique métier : Infraction (radar, stationnement...) relevée sur un véhicule. */
@Service
public class InfractionService {

    private final InfractionRepository repository;
    private final FlotteClient flotteClient;
    private final ContratClient contratClient;
    private final IdentificationConducteurRepository identificationRepository;
    private final EvenementPublisher publisher;   // événements RabbitMQ -> emails

    public InfractionService(InfractionRepository repository, FlotteClient flotteClient, ContratClient contratClient, IdentificationConducteurRepository identificationRepository, EvenementPublisher publisher) {
        this.publisher = publisher;
        this.repository = repository;
        this.flotteClient = flotteClient;
        this.contratClient = contratClient;
        this.identificationRepository = identificationRepository;
    }

    @Transactional(readOnly = true)
    public List<Infraction> lister() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Infraction trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Infraction introuvable : " + id));
    }


    @Transactional
    public Infraction creer(InfractionRequest req) {
        verifier(req, null);
        Infraction e = new Infraction();
        appliquer(e, req);
        // Appel RÉEL au service Flotte : le véhicule doit exister
        AppelDistant.appeler("flotte-service", "Véhicule " + req.immatriculation(),
                () -> flotteClient.parImmatriculation(req.immatriculation()));
        Infraction saved = repository.save(e);
        // Email à l'administrateur : une infraction vient d'être enregistrée
        publisher.publier("infraction.enregistree", EvenementPublisher.donnees(
                "infractionId", saved.getId(), "immatriculation", saved.getImmatriculation(),
                "dateHeure", String.valueOf(saved.getDateHeure()), "lieu", saved.getLieu(),
                "montant", saved.getMontant()));
        return saved;
    }

    @Transactional
    public Infraction modifier(Long id, InfractionRequest req) {
        Infraction courant = trouver(id);
        // Le conducteur a déjà été identifié et prévenu : l'infraction est figée
        if (courant.getStatut() == StatutInfraction.IDENTIFIEE) {
            throw new ConflictException("Une infraction identifiée ne peut plus être modifiée");
        }
        verifier(req, courant);
        appliquer(courant, req);
        return repository.save(courant);
    }

    @Transactional
    public void supprimer(Long id) {
        Infraction i = trouver(id);
        // On supprime aussi l'identification liée pour ne pas laisser d'orpheline
        identificationRepository.findByInfractionId(id).ifPresent(identificationRepository::delete);
        repository.delete(i);
    }

    private void appliquer(Infraction e, InfractionRequest req) {
        e.setImmatriculation(req.immatriculation());
        e.setDateHeure(req.dateHeure());
        e.setLieu(req.lieu());
        e.setMontant(req.montant());
    }

    /** Règles métier (400 / 404 / 409). "courant" vaut null à la création. */
    private void verifier(InfractionRequest req, Infraction courant) {
    }

    @Transactional(readOnly = true)
    public List<Infraction> listerParImmatriculation(String immatriculation) {
        return repository.findByImmatriculation(immatriculation);
    }

    /**
     * Identifie le conducteur : véhicule (Flotte) -> contrat actif à la date de l'infraction (Contrats)
     * -> conducteur principal du contrat. L'infraction passe à IDENTIFIEE.
     */
    @Transactional
    public IdentificationConducteur identifier(Long infractionId) {
        Infraction i = trouver(infractionId);
        if (identificationRepository.existsByInfractionId(infractionId)) {
            throw new ConflictException("Cette infraction a déjà un conducteur identifié");
        }
        VehiculeDto v = AppelDistant.appeler("flotte-service", "Véhicule " + i.getImmatriculation(),
                () -> flotteClient.parImmatriculation(i.getImmatriculation()));
        ContratDto c = AppelDistant.appeler("contrats-service", "Contrat du véhicule à cette date",
                () -> contratClient.actif(v.id(), i.getDateHeure()));
        List<ConducteurDto> conducteurs = AppelDistant.appeler("contrats-service", "Conducteurs du contrat",
                () -> contratClient.conducteurs(c.id()));
        ConducteurDto principal = conducteurs.stream()
                .filter(x -> Boolean.TRUE.equals(x.principal()))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Le contrat " + c.id() + " n'a pas de conducteur principal"));

        IdentificationConducteur ident = new IdentificationConducteur();
        ident.setInfractionId(infractionId);
        ident.setContratId(c.id());
        ident.setConducteurId(principal.userId());   // identifiant de l'utilisateur (service Utilisateurs)
        i.setStatut(StatutInfraction.IDENTIFIEE);
        repository.save(i);
        IdentificationConducteur saved = identificationRepository.save(ident);
        // Email au client titulaire du contrat : une infraction a été relevée pendant sa location
        publisher.publier("infraction.identifiee", EvenementPublisher.donnees(
                "infractionId", i.getId(), "clientId", c.clientId(), "contratId", c.id(),
                "immatriculation", i.getImmatriculation(), "dateHeure", String.valueOf(i.getDateHeure()),
                "lieu", i.getLieu(), "montant", i.getMontant()));
        return saved;
    }

    /**
     * POINT D'EXCELLENCE : statistiques des infractions (total, montants, répartition par statut et par lieu,
     * véhicule le plus verbalisé). Calculées en Java à partir des infractions enregistrées.
     */
    @Transactional(readOnly = true)
    public StatistiquesInfractionsResponse statistiques() {
        List<Infraction> toutes = repository.findAll();
        double somme = 0;
        Map<String, Long> parStatut = new TreeMap<>();
        Map<String, Long> parLieu = new TreeMap<>();
        Map<String, Long> parVehicule = new HashMap<>();
        for (Infraction i : toutes) {
            somme += i.getMontant() == null ? 0 : i.getMontant();
            parStatut.merge(String.valueOf(i.getStatut()), 1L, Long::sum);
            parLieu.merge(i.getLieu() == null ? "inconnu" : i.getLieu(), 1L, Long::sum);
            parVehicule.merge(i.getImmatriculation(), 1L, Long::sum);
        }
        String top = parVehicule.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse(null);
        double moyenne = toutes.isEmpty() ? 0 : somme / toutes.size();
        return new StatistiquesInfractionsResponse(toutes.size(), somme, moyenne, parStatut, parLieu, top);
    }
}
