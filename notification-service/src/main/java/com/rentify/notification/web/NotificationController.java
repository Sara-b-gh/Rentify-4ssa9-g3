package com.rentify.notification.web;

import com.rentify.notification.domain.Notification;
import com.rentify.notification.domain.StatutNotification;
import com.rentify.notification.dto.TestMailRequest;
import com.rentify.notification.event.PaiementEvent;
import com.rentify.notification.service.NotificationService;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** API REST : historique des emails + outils de test depuis Swagger. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    /** 200 : historique (le plus récent en premier). */
    @GetMapping
    public List<Notification> lister(@RequestHeader(value = "X-Client-Id", required = false) Long client) {
        // Un client ne voit que les emails qui le concernent
        return service.lister().stream()
                .filter(n -> client == null || client.equals(n.getClientId()))
                .toList();
    }

    /** 200 trouvée, 404 introuvable. */
    @GetMapping("/{id}")
    public Notification trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    /** 200 email envoyé, 400 adresse invalide, 503 serveur SMTP injoignable. */
    @PostMapping("/test")
    public ResponseEntity<Notification> test(@Valid @RequestBody TestMailRequest req) {
        return reponse(service.envoyerTest(req.destinataire()));
    }

    /**
     * Simule l'événement "PaiementEnregistre" SANS passer par RabbitMQ
     * (démonstration si RabbitMQ ou Facturation ne sont pas lancés).
     */
    @PostMapping("/paiement-simule")
    public ResponseEntity<Notification> simuler(@Valid @RequestBody PaiementEvent event) {
        Notification n = service.envoyerFacture(event);
        return n == null ? ResponseEntity.status(HttpStatus.CONFLICT).build() : reponse(n);
    }

    /**
     * Simule un événement métier SANS RabbitMQ. {cle} : reservation.confirmee, reservation.annulee,
     * contrat.cree, contrat.cloture, infraction.identifiee, penalite.ajoutee, utilisateur.inscrit,
     * maintenance.terminee. Le corps est le JSON de l'événement (exemples dans le guide).
     * 200 envoyé, 400 clé inconnue, 409 déjà traité, 503 SMTP ou Utilisateurs indisponible.
     */
    @PostMapping("/evenement-simule/{cle}")
    public ResponseEntity<Notification> simulerEvenement(@PathVariable String cle, @RequestBody JsonNode donnees) {
        Notification n = service.envoyerEvenement(cle, donnees);
        return n == null ? ResponseEntity.status(HttpStatus.CONFLICT).build() : reponse(n);
    }

    /** Renvoie un email en échec : 200, 404, 503 si toujours impossible. */
    @PostMapping("/{id}/renvoyer")
    public ResponseEntity<Notification> renvoyer(@PathVariable Long id) {
        return reponse(service.renvoyer(id));
    }

    /** 200 si ENVOYEE, 503 si ECHEC (le détail est dans le champ "erreur"). */
    private ResponseEntity<Notification> reponse(Notification n) {
        HttpStatus status = n.getStatut() == StatutNotification.ENVOYEE ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(status).body(n);
    }
}
