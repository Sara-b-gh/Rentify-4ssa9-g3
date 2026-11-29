package com.rentify.facturation.notification;

import com.rentify.facturation.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class NotificationConsumer {

    private final EmailService emailService;

    public NotificationConsumer(
            EmailService emailService) {

        this.emailService = emailService;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE)
    public void recevoir(PaymentCreatedEvent event) {

        System.out.println(
                "Message RabbitMQ recu : " + event
        );

        emailService.envoyerConfirmation(event);

        System.out.println(
                "Email envoye avec succes"
        );
    }
}