package com.rentify.flotte.dto;

import com.rentify.flotte.domain.*;
import jakarta.validation.constraints.*;
import java.time.*;

/** Données reçues pour créer / modifier : Période pendant laquelle un véhicule n'est pas louable. */
public record PeriodeIndisponibleRequest(
        @NotNull Long vehiculeId,
        @NotNull LocalDate dateDebut,
        @NotNull LocalDate dateFin,
        @NotBlank String motif,
        Long sourceId) {
}
