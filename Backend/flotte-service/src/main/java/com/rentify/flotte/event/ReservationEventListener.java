package com.rentify.flotte.event;

import com.rentify.flotte.service.PeriodeIndisponibleService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Met à jour le calendrier Flotte à la réception des événements Réservation. */
@Component
public class ReservationEventListener {

    private final PeriodeIndisponibleService periodeService;

    public ReservationEventListener(PeriodeIndisponibleService periodeService) {
        this.periodeService = periodeService;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_RESERVATION, autoStartup = "${RABBIT_ENABLED:false}")
    public void recevoir(ReservationEvent event) {
        periodeService.appliquerEvenementReservation(event);
    }
}
