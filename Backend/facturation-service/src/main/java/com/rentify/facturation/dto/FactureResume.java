package com.rentify.facturation.dto;

import java.time.LocalDate;

/** Vue de lecture pour le tableau de bord : aucune requête HTTP par facture. */
public record FactureResume(Long id, Long contratId, Long clientId, LocalDate dateEmission,
                            double montantTotal, double totalPaye, double reste, String statut) {}
