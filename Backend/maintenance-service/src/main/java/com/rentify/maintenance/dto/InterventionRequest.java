package com.rentify.maintenance.dto;

import com.rentify.maintenance.domain.*;
import jakarta.validation.constraints.*;
import java.time.*;

/** Données reçues pour créer / modifier : Intervention de maintenance sur un véhicule, réalisée par un technicien. */
public record InterventionRequest(
        @NotNull Long vehiculeId,
        @NotNull Long technicienId,
        @NotBlank String type,
        @NotNull LocalDate dateDebut,
        @NotNull LocalDate dateFin) {
}
