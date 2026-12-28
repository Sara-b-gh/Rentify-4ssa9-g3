package com.rentify.contrats.dto;

import com.rentify.contrats.domain.*;
import jakarta.validation.constraints.*;
import java.time.*;

/** Données reçues pour créer / modifier : Conducteur autorisé d'un contrat (un seul principal). */
public record ConducteurRequest(
        @NotNull Long contratId,
        @NotNull Long userId,
        @NotNull Boolean principal) {
}
