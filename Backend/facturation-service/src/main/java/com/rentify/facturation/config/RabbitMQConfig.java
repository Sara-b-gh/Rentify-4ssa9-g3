package com.rentify.facturation.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String QUEUE =
            "facturation.notification.queue";

    public static final String EXCHANGE =
            "facturation.exchange";

    public static final String ROUTING_KEY =
            "paiement.created";

    @Bean
    public Queue notificationQueue() {
        return new Queue(QUEUE, true);
    }

    @Bean
    public DirectExchange facturationExchange() {
        return new DirectExchange(EXCHANGE);
    }

    @Bean
    public Binding notificationBinding(
            Queue notificationQueue,
            DirectExchange facturationExchange) {

        return BindingBuilder
                .bind(notificationQueue)
                .to(facturationExchange)
                .with(ROUTING_KEY);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}