package com.rentify.reservation.dto;

/**
 * Estimation de prix AVANT de réserver (point d'excellence Réservation : prix dynamique).
 * La remise dépend de la durée : 10 % dès 7 jours, 15 % dès 14 jours, 20 % dès 30 jours.
 */
public record EstimationResponse(
        long jours, double prixJournalier, double montantBrut,
        int remisePourcent, double remise, double montantNet, boolean disponible) {
}
