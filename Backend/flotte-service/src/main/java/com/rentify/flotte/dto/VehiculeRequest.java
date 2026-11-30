package com.rentify.flotte.dto;

import com.rentify.flotte.domain.*;
import jakarta.validation.constraints.*;
import java.time.*;

/** Données reçues pour créer / modifier : Véhicule du parc. */
public record VehiculeRequest(
        @NotBlank String immatriculation,
        @NotBlank String marque,
        @NotBlank String modele,
        @NotNull @PositiveOrZero Integer kilometrage,
        @NotNull Long categorieId,
        StatutVehicule statut) {
}
