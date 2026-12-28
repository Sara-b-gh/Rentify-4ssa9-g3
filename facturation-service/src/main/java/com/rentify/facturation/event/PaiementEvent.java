package com.rentify.facturation.event;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Événement "PaiementEnregistre" publié sur RabbitMQ à CHAQUE paiement.
 * Il contient tout ce qu'il faut pour écrire la facture : le service
 * Notification n'a donc pas besoin d'interroger la base de Facturation.
 */
public record PaiementEvent(
        String type,              // toujours "PaiementEnregistre"
        Long paiementId,
        Long factureId,
        Long contratId,
        Long clientId,            // le service Notification retrouve l'email via Utilisateurs
        Double montantPaye,       // montant de CE paiement
        String modePaiement,      // ESPECES, CARTE...
        LocalDate datePaiement,
        Double montantTotalFacture,
        Double totalDejaPaye,     // somme de tous les paiements (celui-ci inclus)
        Double resteAPayer,
        boolean factureSoldee,    // true si la facture est entièrement payée
        Instant survenuLe) { }
