# notification-service (port 8088)

Envoie **une facture par email à chaque paiement**.

    Facturation --(événement PaiementEnregistre)--> RabbitMQ --> notification-service --(SMTP)--> email du client

- Écoute la file `notification.paiement` (échange `rentify.events`, clé `paiement.enregistre`).
- Retrouve l'email du client auprès d'Utilisateurs (OpenFeign), envoie l'email HTML, garde l'historique dans `notification_db`.
- SMTP par défaut : **MailHog** (docker-compose) -> boîte de test http://localhost:8025.
- Swagger (via le Gateway) : http://localhost:8080/swagger-ui.html -> choisir "Notification".

Endpoints : `GET /api/notifications`, `POST /api/notifications/test`, `POST /api/notifications/paiement-simule`, `POST /api/notifications/{id}/renvoyer`.
