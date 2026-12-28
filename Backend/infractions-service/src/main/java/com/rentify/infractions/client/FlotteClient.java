package com.rentify.infractions.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

/** Appel synchrone (OpenFeign) vers le service flotte-service. */
@FeignClient(name = "flotte-service", url = "${rentify.flotte.url}")
public interface FlotteClient {
    @GetMapping("/api/vehicules/par-immatriculation/{immatriculation}")
    VehiculeDto parImmatriculation(@PathVariable("immatriculation") String immatriculation);
}
