package com.rentify.facturation.notification;

public record PaymentCreatedEvent(
        Long paiementId,
        Long factureId,
        Double montant,
        String mode
) {
}