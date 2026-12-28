package com.rentify.maintenance.dto;

import java.util.Map;

/**
 * Tableau de bord de la maintenance (point d'excellence Maintenance) :
 * nombre d'interventions par statut, coût total et moyen, coût par véhicule, véhicule le plus coûteux.
 */
public record StatistiquesMaintenanceResponse(
        long total, Map<String, Long> parStatut, double coutTotal, double coutMoyen,
        Map<Long, Double> coutParVehicule, Long vehiculeLePlusCouteux) {
}
