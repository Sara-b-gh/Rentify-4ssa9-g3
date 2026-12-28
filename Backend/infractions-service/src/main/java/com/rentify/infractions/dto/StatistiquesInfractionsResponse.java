package com.rentify.infractions.dto;

import java.util.Map;

/**
 * Tableau de bord des infractions (point d'excellence Infractions) :
 * volume, montants, répartition par statut et par lieu, véhicule le plus verbalisé.
 */
public record StatistiquesInfractionsResponse(
        long total, double montantTotal, double montantMoyen,
        Map<String, Long> parStatut, Map<String, Long> parLieu, String vehiculeLePlusVerbalise) {
}
