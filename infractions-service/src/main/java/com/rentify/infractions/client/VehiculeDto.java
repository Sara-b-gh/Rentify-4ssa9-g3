package com.rentify.infractions.client;

/** Véhicule lu dans le service Flotte (seuls les champs utiles sont lus ; les autres sont ignorés). */
public record VehiculeDto(Long id, String immatriculation, String statut) {
}
