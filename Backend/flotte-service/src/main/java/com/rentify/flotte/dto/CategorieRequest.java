package com.rentify.flotte.dto;

import com.rentify.flotte.domain.*;
import jakarta.validation.constraints.*;
import java.time.*;

/** Données reçues pour créer / modifier : Catégorie de véhicules avec son tarif journalier. */
public record CategorieRequest(
        @NotBlank String nom,
        @NotNull @Positive Double tarifJournalier) {
}
