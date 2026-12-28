package com.rentify.facturation.dto;

import com.rentify.facturation.domain.*;
import jakarta.validation.constraints.*;
import java.time.*;

/** Données reçues pour créer / modifier : Paiement partiel ou total d'une facture. */
public record PaiementRequest(
        @NotNull @Positive Long factureId,
        @NotNull @Positive @Digits(integer = 12, fraction = 3) Double montant,
        @NotNull ModePaiement mode) {
}
