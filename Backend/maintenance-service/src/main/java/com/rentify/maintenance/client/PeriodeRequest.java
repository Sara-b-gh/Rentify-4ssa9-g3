package com.rentify.maintenance.client;

import java.time.LocalDate;

/** Période d'indisponibilité envoyée au service Flotte (seuls les champs utiles sont lus ; les autres sont ignorés). */
public record PeriodeRequest(Long vehiculeId, LocalDate dateDebut, LocalDate dateFin, String motif, Long sourceId) {
}
