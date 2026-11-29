
package com.rentify.facturation.service;

import com.rentify.facturation.domain.*;
import com.rentify.facturation.dto.*;
import com.rentify.facturation.exception.*;
import com.rentify.facturation.repository.*;
import com.rentify.facturation.notification.PaymentCreatedEvent;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Logique métier : paiement partiel ou total
 * d'une facture et notification RabbitMQ.
 */
@Service
public class PaiementService {

    private final PaiementRepository repository;
    private final FactureRepository factureRepository;
    private final ApplicationEventPublisher eventPublisher;

    // Injection des dépendances
    public PaiementService(
            PaiementRepository repository,
            FactureRepository factureRepository,
            ApplicationEventPublisher eventPublisher) {

        this.repository = repository;
        this.factureRepository = factureRepository;
        this.eventPublisher = eventPublisher;
    }

    // Lister tous les paiements
    @Transactional(readOnly = true)
    public List<Paiement> lister() {
        return repository.findAll();
    }

    // Rechercher un paiement par ID
    @Transactional(readOnly = true)
    public Paiement trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Paiement introuvable : " + id));
    }

    // Créer un paiement
    @Transactional
    public Paiement creer(PaiementRequest req) {

        // 1. Vérifier les règles métier
        verifier(req, null);

        // 2. Construire le paiement
        Paiement e = new Paiement();
        appliquer(e, req);

        // 3. Enregistrer le paiement dans MySQL
        Paiement saved = repository.save(e);

        // 4. Actualiser le statut de la facture
        factureRepository.findById(req.factureId())
                .ifPresent(f -> {

                    if (repository.totalPaye(f.getId())
                            >= f.getMontantTotal() - 0.001) {

                        f.setStatut(StatutFacture.PAYEE);
                        factureRepository.save(f);
                    }
                });

        // 5. Publier l'événement de notification
        eventPublisher.publishEvent(
                new PaymentCreatedEvent(
                        saved.getId(),
                        saved.getFactureId(),
                        saved.getMontant(),
                        saved.getMode().name()
                )
        );

        // 6. Retourner le paiement enregistré
        return saved;
    }

    // Affecter les données du DTO au paiement
    private void appliquer(Paiement e, PaiementRequest req) {

        e.setFactureId(req.factureId());
        e.setMontant(req.montant());
        e.setMode(req.mode());
    }

    // Vérification des règles métier
    private void verifier(
            PaiementRequest req,
            Paiement courant) {

        Facture f = factureRepository.findById(req.factureId())
                .orElseThrow(() ->
                        new NotFoundException(
                                "Facture introuvable : "
                                        + req.factureId()));

        // Interdire le paiement d'une facture soldée
        if (f.getStatut() == StatutFacture.PAYEE) {

            throw new ConflictException(
                    "La facture est déjà payée");
        }

        // Calculer le reste à payer
        double reste = f.getMontantTotal()
                - repository.totalPaye(f.getId());

        // Interdire un paiement supérieur au reste
        if (req.montant() > reste + 0.001) {

            throw new ConflictException(
                    "Le montant dépasse le reste à payer ("
                            + reste + ")");
        }
    }

    // Lister les paiements associés à une facture
    @Transactional(readOnly = true)
    public List<Paiement> listerParFacture(Long factureId) {

        return repository.findByFactureId(factureId);
    }
}
