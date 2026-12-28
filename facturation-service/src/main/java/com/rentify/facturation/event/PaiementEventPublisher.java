package com.rentify.facturation.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Publie l'événement de paiement sur RabbitMQ (consommé par le service Notification). */
@Component
public class PaiementEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(PaiementEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final boolean actif;

    public PaiementEventPublisher(RabbitTemplate rabbitTemplate,
                                  @Value("${rentify.events.exchange}") String exchange,
                                  @Value("${rentify.events.enabled:false}") boolean actif) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.actif = actif;
    }

    /**
     * Publie l'événement APRÈS le commit de la transaction : si le paiement est
     * annulé (rollback), aucune facture n'est envoyée au client.
     */
    public void paiementEnregistre(PaiementEvent event) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    envoyer(event);
                }
            });
        } else {
            envoyer(event);
        }
    }

    private void envoyer(PaiementEvent event) {
        if (!actif) {
            log.info("RabbitMQ désactivé (RABBIT_ENABLED=false) : événement du paiement {} non publié", event.paiementId());
            return;
        }
        try {
            rabbitTemplate.convertAndSend(exchange, RabbitConfig.RK_PAIEMENT_ENREGISTRE, event);
            log.info("Événement PaiementEnregistre publié (paiement {}, facture {})", event.paiementId(), event.factureId());
        } catch (Exception e) {
            // RabbitMQ absent : le paiement reste valide, on journalise seulement
            log.warn("Impossible de publier le paiement {} (RabbitMQ indisponible) : {}", event.paiementId(), e.getMessage());
        }
    }
}
