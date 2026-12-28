package com.rentify.contrats.dto;

import com.rentify.contrats.domain.*;
import jakarta.validation.constraints.*;
import java.time.*;

/** Données reçues pour créer / modifier : Contrat de location issu d'une réservation. */
public record ContratRequest(
        @NotNull Long reservationId,
        @NotNull @PositiveOrZero Integer kmDepart) {
}
