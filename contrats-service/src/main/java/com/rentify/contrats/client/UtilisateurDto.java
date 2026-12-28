package com.rentify.contrats.client;

/** Utilisateur lu dans le service Utilisateurs (seuls les champs utiles sont lus ; les autres sont ignorés). */
public record UtilisateurDto(Long id, String role, Boolean actif) {
}
