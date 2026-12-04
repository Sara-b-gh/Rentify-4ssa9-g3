package com.rentify.notification.repository;

import com.rentify.notification.domain.Notification;
import com.rentify.notification.domain.StatutNotification;
import com.rentify.notification.domain.TypeNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findAllByOrderByIdDesc();

    /** Anti-doublon : RabbitMQ peut livrer deux fois le même message. */
    /** Anti-doublon des autres événements (même clé = même message livré deux fois). */
    boolean existsByCleAndStatut(String cle, StatutNotification statut);

    boolean existsByPaiementIdAndTypeAndStatut(Long paiementId, TypeNotification type, StatutNotification statut);
}
