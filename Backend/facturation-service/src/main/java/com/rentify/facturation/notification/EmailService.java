
package com.rentify.facturation.notification;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${rentify.notification.recipient}")
    private String recipient;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void envoyerConfirmation(PaymentCreatedEvent event) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom("facturation@rentify.test");
        message.setTo(recipient);

        message.setSubject(
                "Rentify - Confirmation de paiement"
        );

        message.setText("""
                Bonjour,

                Votre paiement a été enregistré avec succès.

                Facture : #%d
                Paiement : #%d
                Montant : %.2f DT
                Mode de paiement : %s

                Merci pour votre confiance.

                L'équipe Rentify
                """.formatted(
                event.factureId(),
                event.paiementId(),
                event.montant(),
                event.mode()
        ));

        mailSender.send(message);
    }
}
