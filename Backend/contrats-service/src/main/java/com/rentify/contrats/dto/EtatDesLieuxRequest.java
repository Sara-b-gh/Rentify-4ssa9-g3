package com.rentify.contrats.dto;

import com.rentify.contrats.domain.*;
import jakarta.validation.constraints.*;
import java.time.*;

/** Données reçues pour créer / modifier : État des lieux de départ ou de retour (2 par contrat au maximum). */
public record EtatDesLieuxRequest(
        @NotNull Long contratId,
        @NotNull TypeEtat type,
        @NotBlank String carburant,
        String dommages) {
}
