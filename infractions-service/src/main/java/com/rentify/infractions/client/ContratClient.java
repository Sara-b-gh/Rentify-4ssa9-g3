package com.rentify.infractions.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.List;

/** Appel synchrone (OpenFeign) vers le service contrats-service. */
@FeignClient(name = "contrats-service", url = "${rentify.contrats.url}")
public interface ContratClient {
    @GetMapping("/api/contrats/actif")
    ContratDto actifIso(@RequestParam("vehiculeId") Long vehiculeId,
                        @RequestParam("dateHeure") String dateHeure);

    /** La date est envoyée au format ISO (2026-12-01T10:30:00) : sinon Feign utilise un format local que Contrats refuse (400). */
    default ContratDto actif(Long vehiculeId, LocalDateTime dateHeure) {
        return actifIso(vehiculeId, dateHeure.toString());
    }

    @GetMapping("/api/conducteurs/par-contrat/{contratId}")
    List<ConducteurDto> conducteurs(@PathVariable("contratId") Long contratId);
}
