package com.rentify.notification.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Seuls les champs utiles sont lus ; le reste de la réponse est ignoré. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UtilisateurDto(Long id, String nom, String prenom, String email) { }
