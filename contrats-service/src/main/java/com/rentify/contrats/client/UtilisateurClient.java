package com.rentify.contrats.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

/** Appel synchrone (OpenFeign) vers le service utilisateurs-service. */
@FeignClient(name = "utilisateurs-service", url = "${rentify.utilisateurs.url}")
public interface UtilisateurClient {
    @GetMapping("/api/utilisateurs/{id}")
    UtilisateurDto trouver(@PathVariable("id") Long id);

    @GetMapping("/api/permis/par-utilisateur/{utilisateurId}")
    PermisDto permis(@PathVariable("utilisateurId") Long utilisateurId);
}
