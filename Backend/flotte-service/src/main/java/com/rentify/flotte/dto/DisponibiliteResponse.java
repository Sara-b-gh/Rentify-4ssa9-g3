package com.rentify.flotte.dto;

/** Réponse de GET /api/vehicules/{id}/disponibilite (lue par le service Réservation). */
public record DisponibiliteResponse(boolean disponible, double prixJournalier) {
}
