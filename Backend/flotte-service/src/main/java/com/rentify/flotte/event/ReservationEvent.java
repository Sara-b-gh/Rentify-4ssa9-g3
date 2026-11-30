package com.rentify.flotte.event;

import java.time.Instant;
import java.time.LocalDate;

/** Contrat publié par reservation-service pour les réservations confirmées et annulées. */
public record ReservationEvent(
        String type,
        Long reservationId,
        Long clientId,
        Long vehiculeId,
        LocalDate dateDebut,
        LocalDate dateFin,
        Instant survenuLe) {
}
