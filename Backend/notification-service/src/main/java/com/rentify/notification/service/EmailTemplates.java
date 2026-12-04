package com.rentify.notification.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rentify.notification.domain.TypeNotification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Modèles d'email (sujet + corps HTML) de chaque événement métier. */
public final class EmailTemplates {

    private EmailTemplates() {
    }

    /** Email prêt à envoyer. */
    public record Email(TypeNotification type, String sujet, String corps) { }

    /** Construit l'email d'une clé de routage ; null si la clé est inconnue. */
    public static Email pour(String cle, JsonNode d, String nom) {
        switch (cle) {
            case "reservation.confirmee":
                return new Email(TypeNotification.RESERVATION_CONFIRMEE,
                        "Rentify - Réservation n° " + t(d, "reservationId") + " confirmée",
                        gabarit("Réservation confirmée", nom, "Votre réservation est confirmée :",
                                lignes("Réservation n°", t(d, "reservationId"), "Véhicule n°", t(d, "vehiculeId"),
                                        "Du", t(d, "dateDebut"), "Au", t(d, "dateFin"),
                                        "Montant estimé", m(d, "montant")),
                                "Bon voyage avec Rentify !"));
            case "reservation.annulee":
                return new Email(TypeNotification.RESERVATION_ANNULEE,
                        "Rentify - Réservation n° " + t(d, "reservationId") + " annulée",
                        gabarit("Réservation annulée", nom, "Votre réservation a bien été annulée :",
                                lignes("Réservation n°", t(d, "reservationId"), "Véhicule n°", t(d, "vehiculeId"),
                                        "Du", t(d, "dateDebut"), "Au", t(d, "dateFin")),
                                "Le véhicule est de nouveau disponible sur ces dates."));
            case "contrat.cree":
                return new Email(TypeNotification.CONTRAT_CREE,
                        "Rentify - Contrat n° " + t(d, "contratId") + " : votre location est enregistrée",
                        gabarit("Contrat de location", nom, "Votre contrat de location a été créé :",
                                lignes("Contrat n°", t(d, "contratId"), "Réservation n°", t(d, "reservationId"),
                                        "Véhicule n°", t(d, "vehiculeId"), "Du", t(d, "dateDebut"),
                                        "Au", t(d, "dateFin"), "Kilométrage de départ", t(d, "kmDepart") + " km"),
                                "Conservez cet email : il rappelle les conditions de départ."));
            case "contrat.cloture":
                return new Email(TypeNotification.CONTRAT_CLOTURE,
                        "Rentify - Contrat n° " + t(d, "contratId") + " clôturé : récapitulatif",
                        gabarit("Fin de location", nom, "Votre location est terminée. Récapitulatif :",
                                lignes("Contrat n°", t(d, "contratId"), "Véhicule n°", t(d, "vehiculeId"),
                                        "Du", t(d, "dateDebut"), "Au", t(d, "dateFin"),
                                        "Kilométrage de départ", t(d, "kmDepart") + " km",
                                        "Kilométrage de retour", t(d, "kmRetour") + " km",
                                        "Distance parcourue", t(d, "distance") + " km"),
                                "Merci d'avoir choisi Rentify. Votre facture vous sera envoyée."));
            case "infraction.identifiee":
                return new Email(TypeNotification.INFRACTION_IDENTIFIEE,
                        "Rentify - Infraction relevée pendant votre location (contrat n° " + t(d, "contratId") + ")",
                        gabarit("Infraction relevée", nom,
                                "Une infraction a été relevée avec le véhicule loué et vous a été attribuée :",
                                lignes("Infraction n°", t(d, "infractionId"), "Contrat n°", t(d, "contratId"),
                                        "Immatriculation", t(d, "immatriculation"), "Date et heure", t(d, "dateHeure"),
                                        "Lieu", t(d, "lieu"), "Montant", m(d, "montant")),
                                "Une pénalité pourra être ajoutée à votre facture."));
            case "penalite.ajoutee":
                return new Email(TypeNotification.PENALITE_AJOUTEE,
                        "Rentify - Pénalité ajoutée à votre facture n° " + t(d, "factureId"),
                        gabarit("Pénalité ajoutée", nom, "Une pénalité a été ajoutée à votre facture :",
                                lignes("Facture n°", t(d, "factureId"), "Infraction n°", t(d, "infractionId"),
                                        "Montant de la pénalité", m(d, "montantPenalite"),
                                        "Nouveau total de la facture", m(d, "nouveauTotal")),
                                "Vous pouvez régler le solde depuis votre espace client."));
            case "utilisateur.inscrit":
                return new Email(TypeNotification.INSCRIPTION,
                        "Bienvenue sur Rentify !",
                        gabarit("Bienvenue sur Rentify", nom, "Votre compte a bien été créé :",
                                lignes("Email de connexion", t(d, "email"), "Profil", t(d, "role")),
                                "Vous pouvez maintenant réserver un véhicule."));
            case "maintenance.terminee":
                return new Email(TypeNotification.MAINTENANCE_TERMINEE,
                        "Rentify - Maintenance terminée : véhicule n° " + t(d, "vehiculeId"),
                        gabarit("Maintenance terminée", nom, "L'intervention suivante est terminée :",
                                lignes("Intervention n°", t(d, "interventionId"), "Véhicule n°", t(d, "vehiculeId"),
                                        "Type", t(d, "typeIntervention"), "Du", t(d, "dateDebut"),
                                        "Au", t(d, "dateFin"), "Coût", m(d, "cout")),
                                "Le véhicule est de nouveau disponible dans la flotte."));
            case "vehicule.ajoute":
                return new Email(TypeNotification.VEHICULE_AJOUTE,
                        "Rentify - Nouveau véhicule dans la flotte : " + t(d, "immatriculation"),
                        gabarit("Véhicule ajouté", nom, "Un véhicule vient d'être ajouté à la flotte :",
                                lignes("Véhicule n°", t(d, "vehiculeId"), "Immatriculation", t(d, "immatriculation"),
                                        "Marque", t(d, "marque"), "Modèle", t(d, "modele"),
                                        "Kilométrage", t(d, "kilometrage") + " km", "Statut", t(d, "statut")),
                                "Il est visible dans le catalogue de location."));
            case "vehicule.statut.modifie":
                return new Email(TypeNotification.VEHICULE_STATUT_MODIFIE,
                        "Rentify - Véhicule " + t(d, "immatriculation") + " : statut " + t(d, "nouveauStatut"),
                        gabarit("Changement de statut", nom, "Le statut d'un véhicule a changé :",
                                lignes("Véhicule n°", t(d, "vehiculeId"), "Immatriculation", t(d, "immatriculation"),
                                        "Marque et modèle", t(d, "marque") + " " + t(d, "modele"),
                                        "Ancien statut", t(d, "ancienStatut"), "Nouveau statut", t(d, "nouveauStatut")),
                                "Un véhicule non disponible n'apparaît plus dans la recherche de location."));
            case "infraction.enregistree":
                return new Email(TypeNotification.INFRACTION_ENREGISTREE,
                        "Rentify - Infraction n° " + t(d, "infractionId") + " enregistrée (" + t(d, "immatriculation") + ")",
                        gabarit("Infraction enregistrée", nom, "Une nouvelle infraction a été enregistrée :",
                                lignes("Infraction n°", t(d, "infractionId"), "Immatriculation", t(d, "immatriculation"),
                                        "Date et heure", t(d, "dateHeure"), "Lieu", t(d, "lieu"),
                                        "Montant", m(d, "montant")),
                                "Le conducteur doit maintenant être identifié à partir du contrat en cours."));
            case "intervention.planifiee":
                return new Email(TypeNotification.INTERVENTION_PLANIFIEE,
                        "Rentify - Intervention n° " + t(d, "interventionId") + " planifiée : véhicule n° " + t(d, "vehiculeId"),
                        gabarit("Intervention planifiée", nom, "Une intervention de maintenance vous est confiée :",
                                lignes("Intervention n°", t(d, "interventionId"), "Véhicule n°", t(d, "vehiculeId"),
                                        "Type", t(d, "typeIntervention"), "Du", t(d, "dateDebut"), "Au", t(d, "dateFin")),
                                "Le véhicule est indisponible à la location pendant cette période."));
            case "intervention.annulee":
                return new Email(TypeNotification.INTERVENTION_ANNULEE,
                        "Rentify - Intervention n° " + t(d, "interventionId") + " annulée",
                        gabarit("Intervention annulée", nom, "L'intervention suivante a été annulée :",
                                lignes("Intervention n°", t(d, "interventionId"), "Véhicule n°", t(d, "vehiculeId"),
                                        "Type", t(d, "typeIntervention"), "Du", t(d, "dateDebut"), "Au", t(d, "dateFin")),
                                "Le véhicule est de nouveau disponible sur cette période."));
            default:
                return null;
        }
    }

    /** Valeur texte d'un champ ; "-" si le champ est absent ou vide. */
    static String t(JsonNode d, String champ) {
        JsonNode n = d.path(champ);
        return n.isMissingNode() || n.isNull() || n.asText().isBlank() ? "-" : n.asText();
    }

    /** Montant en dinar tunisien (ex. 100.00 TND) ; "-" si absent. */
    static String m(JsonNode d, String champ) {
        JsonNode n = d.path(champ);
        return n.isMissingNode() || n.isNull() ? "-" : String.format(Locale.US, "%.2f TND", n.asDouble());
    }

    private static List<String[]> lignes(String... paires) {
        List<String[]> l = new ArrayList<>();
        for (int i = 0; i + 1 < paires.length; i += 2) {
            l.add(new String[]{paires[i], paires[i + 1]});
        }
        return l;
    }

    private static String gabarit(String titre, String nom, String intro, List<String[]> lignes, String conclusion) {
        StringBuilder sb = new StringBuilder();
        sb.append("<html><body style='font-family:Arial,sans-serif;color:#222'>")
          .append("<h2 style='color:#0b5ed7'>Rentify - ").append(echapper(titre)).append("</h2>")
          .append("<p>Bonjour ").append(echapper(nom)).append(",</p>")
          .append("<p>").append(echapper(intro)).append("</p>")
          .append("<table border='1' cellpadding='8' cellspacing='0' style='border-collapse:collapse'>");
        for (String[] l : lignes) {
            sb.append("<tr><td style='background:#f3f4f6'>").append(echapper(l[0])).append("</td><td>")
              .append(echapper(l[1])).append("</td></tr>");
        }
        sb.append("</table><p>").append(echapper(conclusion)).append("</p>")
          .append("<p style='color:#666'>Rentify - location de voitures</p></body></html>");
        return sb.toString();
    }

    /** Évite d'injecter du HTML venant d'un texte saisi par un utilisateur. */
    private static String echapper(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
