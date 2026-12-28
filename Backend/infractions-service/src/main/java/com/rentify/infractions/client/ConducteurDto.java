package com.rentify.infractions.client;

/** Conducteur lu dans le service Contrats (seuls les champs utiles sont lus ; les autres sont ignorés). */
public record ConducteurDto(Long id, Long userId, Boolean principal) {
}
