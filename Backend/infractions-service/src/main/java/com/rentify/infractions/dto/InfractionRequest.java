package com.rentify.infractions.dto;

import com.rentify.infractions.domain.*;
import jakarta.validation.constraints.*;
import java.time.*;

/** Données reçues pour créer / modifier : Infraction (radar, stationnement...) relevée sur un véhicule. */
public record InfractionRequest(
        @NotBlank String immatriculation,
        @NotNull LocalDateTime dateHeure,
        @NotBlank String lieu,
        @NotNull @Positive Double montant) {
}
