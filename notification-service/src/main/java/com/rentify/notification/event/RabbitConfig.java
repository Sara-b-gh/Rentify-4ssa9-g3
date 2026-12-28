package com.rentify.notification.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper.TypePrecedence;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/** Déclare l'échange, la file de Notification et son binding (clé : paiement.enregistre). */
@Configuration
public class RabbitConfig {

    public static final String QUEUE_PAIEMENT = "notification.paiement";
    public static final String RK_PAIEMENT_ENREGISTRE = "paiement.enregistre";

    /** File des autres événements métier et leurs clés de routage (un email par type). */
    public static final String QUEUE_EVENEMENTS = "notification.evenements";
    public static final List<String> CLES_EVENEMENTS = List.of(
            "reservation.confirmee", "reservation.annulee",
            "contrat.cree", "contrat.cloture",
            "infraction.identifiee", "penalite.ajoutee",
            "utilisateur.inscrit", "maintenance.terminee",
            "vehicule.ajoute", "vehicule.statut.modifie",
            "infraction.enregistree",
            "intervention.planifiee", "intervention.annulee");

    /** Échange commun de la plateforme (le même que Réservation et Facturation). */
    @Bean
    public TopicExchange rentifyExchange(@Value("${rentify.events.exchange}") String name) {
        return new TopicExchange(name);
    }

    /** File durable : les messages ne sont pas perdus si Notification est arrêté. */
    @Bean
    public Queue paiementQueue() {
        return QueueBuilder.durable(QUEUE_PAIEMENT).build();
    }

    @Bean
    public Binding paiementBinding(Queue paiementQueue, TopicExchange rentifyExchange) {
        return BindingBuilder.bind(paiementQueue).to(rentifyExchange).with(RK_PAIEMENT_ENREGISTRE);
    }

    /** File durable + un binding par clé de routage. */
    @Bean
    public Declarables evenementsDeclarables(TopicExchange rentifyExchange) {
        Queue queue = QueueBuilder.durable(QUEUE_EVENEMENTS).build();
        List<Declarable> elements = new ArrayList<>();
        elements.add(queue);
        for (String cle : CLES_EVENEMENTS) {
            elements.add(BindingBuilder.bind(queue).to(rentifyExchange).with(cle));
        }
        return new Declarables(elements);
    }

    /** JSON ; le type est déduit du paramètre du @RabbitListener (pas de l'en-tête de l'émetteur). */
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        converter.setTypePrecedence(TypePrecedence.INFERRED);
        return converter;
    }
}
