package com.rentify.facturation.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Calculs arrondis au millime tunisien, compatible avec le stockage historique Double. */
final class Montants {
    private Montants() {}
    static BigDecimal decimal(double valeur) {
        return BigDecimal.valueOf(valeur).setScale(3, RoundingMode.HALF_UP);
    }
    static double arrondir(double valeur) { return decimal(valeur).doubleValue(); }
    static double reste(double total, double paye) {
        return decimal(total).subtract(decimal(paye)).max(BigDecimal.ZERO).doubleValue();
    }
}
