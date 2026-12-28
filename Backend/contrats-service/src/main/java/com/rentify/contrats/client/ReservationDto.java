package com.rentify.contrats.client;

import java.time.LocalDate;

/** Réservation lue dans le service Réservation (seuls les champs utiles sont lus ; les autres sont ignorés). */
public record ReservationDto(Long id, Long clientId, Long vehiculeId, LocalDate dateDebut, LocalDate dateFin, String statut) {
}
