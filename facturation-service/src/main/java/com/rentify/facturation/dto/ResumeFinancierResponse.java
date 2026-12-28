package com.rentify.facturation.dto;

/** Résumé financier de l'agence (point d'excellence Facturation). */
public record ResumeFinancierResponse(
        long nombreFactures, double totalFacture, double totalEncaisse,
        double totalImpaye, long facturesImpayees) {
}
