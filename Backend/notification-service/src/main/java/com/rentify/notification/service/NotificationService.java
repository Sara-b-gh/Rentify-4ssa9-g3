package com.rentify.notification.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rentify.notification.client.UtilisateurClient;
import com.rentify.notification.client.UtilisateurDto;
import com.rentify.notification.domain.*;
import com.rentify.notification.event.PaiementEvent;
import com.rentify.notification.exception.BadRequestException;
import com.rentify.notification.exception.NotFoundException;
import com.rentify.notification.repository.NotificationRepository;
import feign.FeignException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/** Envoie les emails (SMTP) et garde l'historique dans notification_db. */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repository;
    private final UtilisateurClient utilisateurClient;
    private final JavaMailSender mailSender;
    private final String expediteur;
    private final String destinataireForce;

    /** Adresse de l'administrateur : destinataire des événements sans client (véhicule ajouté, infraction relevée...). */
    @Value("${rentify.notification.admin-email:admin@rentify.tn}")
    private String adminEmail = "admin@rentify.tn";

    public NotificationService(NotificationRepository repository,
                               UtilisateurClient utilisateurClient,
                               JavaMailSender mailSender,
                               @Value("${rentify.notification.from:facturation@rentify.tn}") String expediteur,
                               @Value("${rentify.notification.destinataire-force:}") String destinataireForce) {
        this.repository = repository;
        this.utilisateurClient = utilisateurClient;
        this.mailSender = mailSender;
        this.expediteur = expediteur;
        this.destinataireForce = destinataireForce;
    }

    public List<Notification> lister() {
        return repository.findAllByOrderByIdDesc();
    }

    public Notification trouver(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Notification introuvable : " + id));
    }

    /**
     * Envoie la facture d'un paiement. Ne lève jamais d'exception SMTP : l'échec est
     * enregistré (statut ECHEC) pour pouvoir renvoyer l'email plus tard.
     */
    public Notification envoyerFacture(PaiementEvent e) {
        // Anti-doublon : un message RabbitMQ livré deux fois n'envoie qu'un seul email
        if (repository.existsByPaiementIdAndTypeAndStatut(e.paiementId(), TypeNotification.FACTURE_PAIEMENT, StatutNotification.ENVOYEE)) {
            log.info("Facture du paiement {} déjà envoyée : message ignoré", e.paiementId());
            return null;
        }
        Notification n = new Notification();
        n.setType(TypeNotification.FACTURE_PAIEMENT);
        n.setClientId(e.clientId());
        n.setPaiementId(e.paiementId());
        n.setFactureId(e.factureId());
        n.setSujet(FactureEmailBuilder.sujet(e));

        String nomClient = "Client n° " + e.clientId();
        String email = null;
        String erreurClient = null;
        try {
            UtilisateurDto client = utilisateurClient.trouver(e.clientId());
            email = client.email();
            nomClient = ((client.prenom() == null ? "" : client.prenom()) + " " + (client.nom() == null ? "" : client.nom())).trim();
        } catch (FeignException ex) {
            erreurClient = ex.status() == 404
                    ? "Client " + e.clientId() + " introuvable dans Utilisateurs"
                    : "Service Utilisateurs indisponible (" + ex.getClass().getSimpleName() + ")";
        }
        n.setCorps(FactureEmailBuilder.corps(e, nomClient));

        if (erreurClient != null) {
            return echec(n, erreurClient);
        }
        return envoyer(n, email);
    }

    /**
     * Envoie l'email d'un événement métier (réservation, contrat, infraction, pénalité,
     * inscription, maintenance). Retourne null si le même message a déjà été traité.
     */
    public Notification envoyerEvenement(String cle, JsonNode d) {
        if (EmailTemplates.pour(cle, d, "") == null) {
            throw new BadRequestException("Événement inconnu : " + cle);
        }
        // Anti-doublon : même type + même objet + même horodatage = même message livré deux fois
        String horodatage = d.path("survenuLe").asText("");
        String cleUnique = horodatage.isBlank() ? null
                : cle + ":" + d.path(identifiantPrincipal(cle)).asText("") + ":" + horodatage;
        if (cleUnique != null && repository.existsByCleAndStatut(cleUnique, StatutNotification.ENVOYEE)) {
            log.info("Événement {} déjà traité : message ignoré", cleUnique);
            return null;
        }

        // Destinataire : l'email est dans l'événement (inscription) ou retrouvé via Utilisateurs
        String email = d.path("email").asText(null);
        String nom = ((d.path("prenom").asText("") + " " + d.path("nom").asText("")).trim());
        Long destinataireId = idDestinataire(d);
        String erreurClient = null;
        if (email == null && destinataireId != null) {
            try {
                UtilisateurDto u = utilisateurClient.trouver(destinataireId);
                email = u.email();
                nom = ((u.prenom() == null ? "" : u.prenom()) + " " + (u.nom() == null ? "" : u.nom())).trim();
            } catch (FeignException ex) {
                erreurClient = ex.status() == 404
                        ? "Utilisateur " + destinataireId + " introuvable dans Utilisateurs"
                        : "Service Utilisateurs indisponible (" + ex.getClass().getSimpleName() + ")";
            }
        }
        // Événement sans client ni technicien (flotte, infractions relevées) : l'email va à l'administrateur
        if (email == null && destinataireId == null) {
            email = adminEmail;
            nom = "administrateur";
        }
        if (nom.isBlank()) {
            nom = destinataireId == null ? "client" : "utilisateur n° " + destinataireId;
        }

        EmailTemplates.Email mail = EmailTemplates.pour(cle, d, nom);
        Notification n = new Notification();
        n.setType(mail.type());
        n.setClientId(destinataireId);
        n.setCle(cleUnique);
        n.setSujet(mail.sujet());
        n.setCorps(mail.corps());
        if (erreurClient != null) {
            return echec(n, erreurClient);
        }
        return envoyer(n, email);
    }

    /** Champ qui identifie l'objet de l'événement (sert à la clé anti-doublon). */
    private static String identifiantPrincipal(String cle) {
        switch (cle) {
            case "reservation.confirmee":
            case "reservation.annulee": return "reservationId";
            case "contrat.cree":
            case "contrat.cloture": return "contratId";
            case "infraction.identifiee": return "infractionId";
            case "penalite.ajoutee": return "penaliteId";
            case "utilisateur.inscrit": return "utilisateurId";
            case "vehicule.ajoute":
            case "vehicule.statut.modifie": return "vehiculeId";
            case "infraction.enregistree": return "infractionId";
            default: return "interventionId";   // intervention.planifiee / annulee / maintenance.terminee
        }
    }

    /** Utilisateur à prévenir : le client, ou le technicien pour la maintenance. */
    private static Long idDestinataire(JsonNode d) {
        for (String champ : new String[]{"clientId", "technicienId", "utilisateurId"}) {
            if (d.hasNonNull(champ)) {
                return d.get(champ).asLong();
            }
        }
        return null;
    }

    /** Email de test (vérifie la configuration SMTP depuis Swagger). */
    public Notification envoyerTest(String destinataire) {
        Notification n = new Notification();
        n.setType(TypeNotification.TEST);
        n.setSujet("Rentify - email de test");
        n.setCorps("<html><body><h3>Rentify</h3><p>La configuration SMTP fonctionne.</p></body></html>");
        return envoyer(n, destinataire);
    }

    /** Renvoie un email en échec (ex. après avoir relancé le serveur SMTP). */
    public Notification renvoyer(Long id) {
        Notification n = trouver(id);
        if (n.getStatut() == StatutNotification.ENVOYEE) {
            return n;
        }
        String email = n.getDestinataire();
        if (email == null && n.getClientId() != null) {
            try {
                email = utilisateurClient.trouver(n.getClientId()).email();
            } catch (FeignException ex) {
                return echec(n, "Service Utilisateurs indisponible ou client introuvable");
            }
        }
        return envoyer(n, email);
    }

    /** Envoi SMTP + sauvegarde du résultat. */
    private Notification envoyer(Notification n, String destinataire) {
        // Mode démo : tous les emails vers une seule boîte (ex. la vôtre)
        String cible = destinataireForce.isBlank() ? destinataire : destinataireForce;
        n.setDestinataire(cible);
        if (cible == null || cible.isBlank()) {
            return echec(n, "Aucune adresse email pour le destinataire");
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(expediteur);
            helper.setTo(cible);
            helper.setSubject(n.getSujet());
            helper.setText(n.getCorps(), true);   // true = contenu HTML
            mailSender.send(message);
            n.setStatut(StatutNotification.ENVOYEE);
            n.setErreur(null);
            n.setDateEnvoi(LocalDateTime.now());
            log.info("Email '{}' envoyé à {}", n.getSujet(), cible);
            return repository.save(n);
        } catch (Exception ex) {
            return echec(n, "Envoi SMTP impossible : " + ex.getMessage());
        }
    }

    private Notification echec(Notification n, String raison) {
        log.warn("Notification en échec : {}", raison);
        n.setStatut(StatutNotification.ECHEC);
        n.setErreur(raison.length() > 1000 ? raison.substring(0, 1000) : raison);
        n.setDateEnvoi(LocalDateTime.now());
        return repository.save(n);
    }
}
