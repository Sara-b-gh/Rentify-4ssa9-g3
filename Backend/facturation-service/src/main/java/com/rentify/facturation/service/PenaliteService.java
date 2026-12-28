package com.rentify.facturation.service;

import com.rentify.facturation.domain.*;
import com.rentify.facturation.dto.*;
import com.rentify.facturation.exception.*;
import com.rentify.facturation.repository.*;
import com.rentify.facturation.client.*;
import com.rentify.facturation.event.EvenementPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

/** Logique métier : Pénalité (issue d'une infraction) ajoutée au montant d'une facture. */
@Service
public class PenaliteService {

    private final PenaliteRepository repository;
    private final FactureRepository factureRepository;
    private final InfractionClient infractionClient;
    private final EvenementPublisher publisher;   // événements RabbitMQ -> emails

    public PenaliteService(PenaliteRepository repository, FactureRepository factureRepository, InfractionClient infractionClient, EvenementPublisher publisher) {
        this.publisher = publisher;
        this.repository = repository;
        this.factureRepository = factureRepository;
        this.infractionClient = infractionClient;
    }

    @Transactional(readOnly = true)
    public List<Penalite> lister() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Penalite trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Pénalité introuvable : " + id));
    }


    @Transactional
    public Penalite creer(PenaliteRequest req) {
        Facture f = verifier(req);
        Penalite e = new Penalite();
        appliquer(e, req);
        // Appels RÉELS au service Infractions : infraction identifiée et appartenant au contrat de la facture
        InfractionDto i = AppelDistant.appeler("infractions-service", "Infraction",
                () -> infractionClient.trouver(req.infractionId()));
        if (!"IDENTIFIEE".equals(i.statut())) {
            throw new ConflictException("L'infraction n'est pas encore identifiée");
        }
        IdentificationDto ident = AppelDistant.appeler("infractions-service", "Identification de l'infraction",
                () -> infractionClient.parInfraction(req.infractionId()));
        if (!ident.contratId().equals(f.getContratId())) {
            throw new ConflictException("Cette infraction concerne un autre contrat que celui de la facture");
        }
        if (i.montant() == null || !Double.isFinite(i.montant()) || i.montant() <= 0) {
            throw new ConflictException("Montant de l'infraction invalide");
        }
        e.setMontant(Montants.arrondir(i.montant()));
        Penalite saved = repository.save(e);
        // La pénalité augmente le montant total de la facture
        {
            Facture facture = f;
            facture.setMontantTotal(Montants.decimal(facture.getMontantTotal()).add(Montants.decimal(saved.getMontant())).doubleValue());
            factureRepository.save(facture);
            // Email au client : pénalité ajoutée à sa facture
            publisher.publier("penalite.ajoutee", EvenementPublisher.donnees(
                    "penaliteId", saved.getId(), "factureId", facture.getId(), "contratId", facture.getContratId(),
                    "clientId", facture.getClientId(), "infractionId", saved.getInfractionId(),
                    "montantPenalite", saved.getMontant(), "nouveauTotal", facture.getMontantTotal()));
        }
        return saved;
    }

    private void appliquer(Penalite e, PenaliteRequest req) {
        e.setFactureId(req.factureId());
        e.setInfractionId(req.infractionId());
    }

    /** Règles métier (400 / 404 / 409). "courant" vaut null à la création. */
    private Facture verifier(PenaliteRequest req) {
        Facture f = factureRepository.verrouiller(req.factureId())
                .orElseThrow(() -> new NotFoundException("Facture introuvable : " + req.factureId()));
        if (f.getStatut() == StatutFacture.PAYEE) {
            throw new ConflictException("Impossible d'ajouter une pénalité à une facture payée");
        }
        if (repository.existsByInfractionId(req.infractionId())) {
            throw new ConflictException("Cette infraction est déjà facturée");
        }
        return f;
    }

    @Transactional(readOnly = true)
    public List<Penalite> listerParFacture(Long factureId) {
        return repository.findByFactureId(factureId);
    }
}
