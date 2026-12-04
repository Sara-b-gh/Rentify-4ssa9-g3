package com.rentify.notification.event;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rentify.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Reçoit tous les autres événements métier (réservation, contrat, infraction, pénalité,
 * inscription, maintenance).
 *
 * Le corps JSON est lu comme une simple Map : Notification n'a besoin d'aucune classe
 * des autres services. Avec le type Map, le convertisseur ignore l'en-tête "__TypeId__"
 * envoyé par l'émetteur (ex. com.rentify.reservation.event.ReservationEvent), classe
 * qui n'existe pas dans ce microservice.
 */
@Component
public class EvenementListener {

    private static final Logger log = LoggerFactory.getLogger(EvenementListener.class);

    private final NotificationService service;
    private final ObjectMapper mapper;

    public EvenementListener(NotificationService service, ObjectMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_EVENEMENTS)
    public void surEvenement(@Payload Map<String, Object> corps,
                             @Header(AmqpHeaders.RECEIVED_ROUTING_KEY) String cle) {
        JsonNode donnees = mapper.valueToTree(corps);   // même structure JSON qu'avant
        log.info("Événement reçu : {}", cle);
        service.envoyerEvenement(cle, donnees);
    }
}
