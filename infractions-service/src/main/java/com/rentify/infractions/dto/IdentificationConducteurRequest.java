package com.rentify.infractions.dto;

import com.rentify.infractions.domain.*;
import jakarta.validation.constraints.*;
import java.time.*;

/** Données reçues pour créer / modifier : Conducteur identifié pour une infraction (0 ou 1 par infraction). */
public record IdentificationConducteurRequest(
        @NotNull Long infractionId,
        @NotNull Long contratId,
        @NotNull Long conducteurId) {
}
