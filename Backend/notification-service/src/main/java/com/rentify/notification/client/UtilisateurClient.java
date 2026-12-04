package com.rentify.notification.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Appel synchrone (OpenFeign) vers utilisateurs-service pour retrouver l'email du client. */
@FeignClient(name = "utilisateurs-service", url = "${rentify.utilisateurs.url:}")
public interface UtilisateurClient {

    /** GET /api/utilisateurs/{id} est public dans Utilisateurs (lecture interne). */
    @GetMapping("/api/utilisateurs/{id}")
    UtilisateurDto trouver(@PathVariable("id") Long id);
}
