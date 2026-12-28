package com.rentify.contrats.client;

/** Permis lu dans le service Utilisateurs (seuls les champs utiles sont lus ; les autres sont ignorés). */
public record PermisDto(Long id, String numero, Boolean valide) {
}
