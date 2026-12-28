package com.rentify.facturation.service;

import com.rentify.facturation.domain.*;
import com.rentify.facturation.dto.*;
import com.rentify.facturation.exception.*;
import com.rentify.facturation.repository.*;
import com.rentify.facturation.client.*;
import com.rentify.facturation.event.PaiementEvent;
import com.rentify.facturation.event.PaiementEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

/** Logique métier : Paiement partiel ou total d'une facture. */
@Service
public class PaiementService {

    private final PaiementRepository repository;
    private final FactureRepository factureRepository;
    private final PaiementEventPublisher publisher;   // envoie l'événement vers RabbitMQ

    public PaiementService(PaiementRepository repository, FactureRepository factureRepository,
                           PaiementEventPublisher publisher) {
        this.repository = repository;
        this.factureRepository = factureRepository;
        this.publisher = publisher;
    }

    @Transactional(readOnly = true)
    public List<Paiement> lister() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Paiement trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Paiement introuvable : " + id));
    }


    @Transactional
    public Paiement creer(PaiementRequest req) {
        Facture f = verifier(req);
        Paiement e = new Paiement();
        appliquer(e, req);
        Paiement saved = repository.save(e);
        // Facture soldée => statut PAYEE
        {
            double totalPaye = Montants.arrondir(repository.totalPaye(f.getId()));
            boolean soldee = Montants.reste(f.getMontantTotal(), totalPaye) == 0.0;
            if (soldee) {
                f.setStatut(StatutFacture.PAYEE);
                factureRepository.save(f);
            }
            // Notification : un événement par paiement (la facture est envoyée par email)
            publisher.paiementEnregistre(new PaiementEvent(
                    "PaiementEnregistre", saved.getId(), f.getId(), f.getContratId(), f.getClientId(),
                    saved.getMontant(), saved.getMode().name(), saved.getDatePaiement(),
                    f.getMontantTotal(), totalPaye, Montants.reste(f.getMontantTotal(), totalPaye),
                    soldee, Instant.now()));
        }
        return saved;
    }

    private void appliquer(Paiement e, PaiementRequest req) {
        e.setFactureId(req.factureId());
        e.setMontant(req.montant());
        e.setMode(req.mode());
    }

    /** Règles métier (400 / 404 / 409). "courant" vaut null à la création. */
    private Facture verifier(PaiementRequest req) {
        if (req.montant() == null || !Double.isFinite(req.montant()) || req.montant() <= 0 ||
                java.math.BigDecimal.valueOf(req.montant()).stripTrailingZeros().scale() > 3) {
            throw new BadRequestException("Montant positif avec au maximum trois décimales requis");
        }
        Facture f = factureRepository.verrouiller(req.factureId())
                .orElseThrow(() -> new NotFoundException("Facture introuvable : " + req.factureId()));
        if (f.getStatut() == StatutFacture.PAYEE) {
            throw new ConflictException("La facture est déjà payée");
        }
        double reste = Montants.reste(f.getMontantTotal(), repository.totalPaye(f.getId()));
        if (Montants.decimal(req.montant()).compareTo(Montants.decimal(reste)) > 0) {
            throw new ConflictException("Le montant dépasse le reste à payer (" + reste + ")");
        }
        return f;
    }

    @Transactional(readOnly = true)
    public List<Paiement> listerParFacture(Long factureId) {
        return repository.findByFactureId(factureId);
    }
}
