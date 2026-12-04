package com.rentify.notification.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;

/** Même contenu que l'événement publié par Facturation (contrat d'échange JSON). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PaiementEvent(
        String type,
        @NotNull Long paiementId,
        @NotNull Long factureId,
        Long contratId,
        @NotNull Long clientId,
        @NotNull Double montantPaye,
        String modePaiement,
        LocalDate datePaiement,
        @NotNull Double montantTotalFacture,
        Double totalDejaPaye,
        Double resteAPayer,
        boolean factureSoldee,
        Instant survenuLe) { }
