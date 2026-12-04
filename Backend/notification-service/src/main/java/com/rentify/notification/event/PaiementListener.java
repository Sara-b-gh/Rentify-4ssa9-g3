package com.rentify.notification.event;

import com.rentify.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Reçoit "PaiementEnregistre" depuis RabbitMQ et déclenche l'envoi de la facture par email. */
@Component
public class PaiementListener {

    private static final Logger log = LoggerFactory.getLogger(PaiementListener.class);

    private final NotificationService service;

    public PaiementListener(NotificationService service) {
        this.service = service;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_PAIEMENT)
    public void surPaiement(PaiementEvent event) {
        log.info("Événement reçu : paiement {} de la facture {}", event.paiementId(), event.factureId());
        service.envoyerFacture(event);
    }
}
