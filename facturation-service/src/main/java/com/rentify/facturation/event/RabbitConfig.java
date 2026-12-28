package com.rentify.facturation.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Configuration RabbitMQ côté émetteur (Facturation). */
@Configuration
public class RabbitConfig {

    /** Clé de routage de l'événement : le service Notification s'y abonne. */
    public static final String RK_PAIEMENT_ENREGISTRE = "paiement.enregistre";

    /** Échange commun de la plateforme (le même que Réservation). */
    @Bean
    public TopicExchange rentifyExchange(@Value("${rentify.events.exchange}") String name) {
        return new TopicExchange(name);
    }

    /** Les messages sont envoyés en JSON (lisible dans l'interface RabbitMQ). */
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
