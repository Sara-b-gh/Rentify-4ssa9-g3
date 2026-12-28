package com.rentify.maintenance.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

/** Appel synchrone (OpenFeign) vers le service flotte-service. */
@FeignClient(name = "flotte-service", url = "${rentify.flotte.url}")
public interface FlotteClient {
    @GetMapping("/api/vehicules/{id}")
    VehiculeDto trouver(@PathVariable("id") Long id);

    @PostMapping("/api/periodes-indisponibles")
    void creerPeriode(@RequestBody PeriodeRequest periode);

    @DeleteMapping("/api/periodes-indisponibles/par-source/{sourceId}")
    void supprimerPeriode(@PathVariable("sourceId") Long sourceId);
}
