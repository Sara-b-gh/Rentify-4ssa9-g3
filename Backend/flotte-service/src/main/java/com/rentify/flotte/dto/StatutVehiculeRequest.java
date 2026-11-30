package com.rentify.flotte.dto;

import com.rentify.flotte.domain.StatutVehicule;
import jakarta.validation.constraints.NotNull;

/** Statut demandé pour une mise à jour ciblée du véhicule. */
public record StatutVehiculeRequest(@NotNull StatutVehicule statut) {
}
