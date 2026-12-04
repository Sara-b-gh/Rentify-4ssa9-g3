package com.rentify.notification.service;

import com.rentify.notification.event.PaiementEvent;

import java.util.Locale;

/** Construit le sujet et le corps HTML de l'email de facture. */
public final class FactureEmailBuilder {

    private FactureEmailBuilder() {
    }

    public static String sujet(PaiementEvent e) {
        return "Rentify - Facture n° " + e.factureId() + " : paiement de " + montant(e.montantPaye()) + " reçu";
    }

    /** Corps HTML : récapitulatif du paiement + état de la facture. */
    public static String corps(PaiementEvent e, String nomClient) {
        String etat = e.factureSoldee()
                ? "<b style='color:#1a7f37'>Facture entièrement payée. Merci !</b>"
                : "<b style='color:#b45309'>Reste à payer : " + montant(e.resteAPayer()) + "</b>";
        return "<html><body style='font-family:Arial,sans-serif;color:#222'>"
                + "<h2 style='color:#0b5ed7'>Rentify - Facture n° " + e.factureId() + "</h2>"
                + "<p>Bonjour " + echapper(nomClient) + ",</p>"
                + "<p>Nous avons bien reçu votre paiement. Voici le détail :</p>"
                + "<table border='1' cellpadding='8' cellspacing='0' style='border-collapse:collapse'>"
                + ligne("Facture n°", String.valueOf(e.factureId()))
                + ligne("Contrat n°", e.contratId() == null ? "-" : String.valueOf(e.contratId()))
                + ligne("Paiement n°", String.valueOf(e.paiementId()))
                + ligne("Date du paiement", e.datePaiement() == null ? "-" : e.datePaiement().toString())
                + ligne("Mode de paiement", e.modePaiement() == null ? "-" : e.modePaiement())
                + ligne("Montant payé", montant(e.montantPaye()))
                + ligne("Total de la facture", montant(e.montantTotalFacture()))
                + ligne("Total déjà payé", montant(e.totalDejaPaye()))
                + ligne("Reste à payer", montant(e.resteAPayer()))
                + "</table>"
                + "<p>" + etat + "</p>"
                + "<p style='color:#666'>Rentify - location de voitures</p>"
                + "</body></html>";
    }

    private static String ligne(String libelle, String valeur) {
        return "<tr><td style='background:#f3f4f6'>" + libelle + "</td><td>" + valeur + "</td></tr>";
    }

    /** Montants en dinar tunisien avec 2 décimales (ex. 100.00 TND). */
    static String montant(Double valeur) {
        return String.format(Locale.US, "%.2f TND", valeur == null ? 0.0 : valeur);
    }

    /** Évite d'injecter du HTML venant d'un nom saisi par un utilisateur. */
    private static String echapper(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
