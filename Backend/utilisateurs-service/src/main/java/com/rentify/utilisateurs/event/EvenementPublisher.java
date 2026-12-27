package com.rentify.utilisateurs.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Publie un événement métier sur RabbitMQ (échange rentify.events).
 * Le service Notification l'écoute et envoie l'email correspondant.
 * Aucune dépendance vers Notification : ce service ne sait pas qui écoute.
 */
@Component
public class EvenementPublisher {

    private static final Logger log = LoggerFactory.getLogger(EvenementPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final boolean actif;

    public EvenementPublisher(RabbitTemplate rabbitTemplate,
                              @Value("${rentify.events.exchange}") String exchange,
                              @Value("${rentify.events.enabled:false}") boolean actif) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.actif = actif;
    }

    /** Construit les données de l'événement : donnees("clientId", 1L, "montant", 50.0). Accepte les valeurs null. */
    public static Map<String, Object> donnees(Object... pairesCleValeur) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairesCleValeur.length; i += 2) {
            m.put(String.valueOf(pairesCleValeur[i]), pairesCleValeur[i + 1]);
        }
        return m;
    }

    /**
     * Publie APRÈS le commit de la transaction : si l'opération est annulée (rollback),
     * aucun email n'est envoyé. La clé de routage sert aussi de "type" de l'événement.
     */
    public void publier(String cleRoutage, Map<String, Object> donnees) {
        donnees.put("type", cleRoutage);
        donnees.put("survenuLe", Instant.now().toString());
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    envoyer(cleRoutage, donnees);
                }
            });
        } else {
            envoyer(cleRoutage, donnees);
        }
    }

    private void envoyer(String cleRoutage, Map<String, Object> donnees) {
        if (!actif) {
            log.info("RabbitMQ désactivé (RABBIT_ENABLED=false) : événement {} non publié", cleRoutage);
            return;
        }
        try {
            rabbitTemplate.convertAndSend(exchange, cleRoutage, donnees);
            log.info("Événement {} publié", cleRoutage);
        } catch (Exception e) {
            // RabbitMQ absent : l'opération métier reste valide, on journalise seulement
            log.warn("Impossible de publier {} (RabbitMQ indisponible) : {}", cleRoutage, e.getMessage());
        }
    }
}
