package com.rentify.flotte.dto;

/**
 * Un véhicule proposé par GET /api/vehicules/disponibles : ses caractéristiques,
 * sa catégorie et le prix total calculé sur la période demandée.
 */
public record VehiculeDisponibleResponse(
        Long id, String immatriculation, String marque, String modele, Integer kilometrage,
        Long categorieId, String categorie, double prixJournalier, long nombreJours, double prixTotal) {
}
