package com.rentify.flotte.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper.TypePrecedence;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Topologie RabbitMQ consommée par Flotte. */
@Configuration
public class RabbitConfig {

    public static final String QUEUE_RESERVATION = "flotte.reservation";
    public static final String ROUTING_KEY_CONFIRMED = "reservation.confirmee";
    public static final String ROUTING_KEY_CANCELLED = "reservation.annulee";
    public static final String DEAD_LETTER_EXCHANGE = "rentify.events.dlx";
    public static final String DEAD_LETTER_QUEUE = "flotte.reservation.dlq";
    public static final String DEAD_LETTER_ROUTING_KEY = "flotte.reservation.dead";

    @Bean
    public TopicExchange rentifyExchange(@Value("${rentify.events.exchange}") String name) {
        return new TopicExchange(name, true, false);
    }

    @Bean
    public Queue reservationQueue() {
        return QueueBuilder.durable(QUEUE_RESERVATION)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding reservationConfirmedBinding(@Qualifier("reservationQueue") Queue reservationQueue,
                                               TopicExchange rentifyExchange) {
        return BindingBuilder.bind(reservationQueue).to(rentifyExchange).with(ROUTING_KEY_CONFIRMED);
    }

    @Bean
    public Binding reservationCancelledBinding(@Qualifier("reservationQueue") Queue reservationQueue,
                                               TopicExchange rentifyExchange) {
        return BindingBuilder.bind(reservationQueue).to(rentifyExchange).with(ROUTING_KEY_CANCELLED);
    }

    @Bean
    public DirectExchange reservationDeadLetterExchange() {
        return new DirectExchange(DEAD_LETTER_EXCHANGE, true, false);
    }

    @Bean
    public Queue reservationDeadLetterQueue() {
        return QueueBuilder.durable(DEAD_LETTER_QUEUE).build();
    }

    @Bean
    public Binding reservationDeadLetterBinding(@Qualifier("reservationDeadLetterQueue") Queue reservationDeadLetterQueue,
                                               DirectExchange reservationDeadLetterExchange) {
        return BindingBuilder.bind(reservationDeadLetterQueue)
                .to(reservationDeadLetterExchange)
                .with(DEAD_LETTER_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        converter.setTypePrecedence(TypePrecedence.INFERRED);
        return converter;
    }
}
