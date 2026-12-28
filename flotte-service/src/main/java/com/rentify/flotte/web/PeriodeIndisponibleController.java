package com.rentify.flotte.web;

import com.rentify.flotte.domain.*;
import com.rentify.flotte.dto.*;
import com.rentify.flotte.service.PeriodeIndisponibleService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.util.*;

/** API REST : Période pendant laquelle un véhicule n'est pas louable. */
@RestController
@RequestMapping("/api/periodes-indisponibles")
public class PeriodeIndisponibleController {

    private final PeriodeIndisponibleService service;

    public PeriodeIndisponibleController(PeriodeIndisponibleService service) {
        this.service = service;
    }

    /** 200 : liste complète. */
    @GetMapping
    public List<PeriodeIndisponible> lister() {
        return service.lister();
    }

    /** 200 trouvé, 404 introuvable. */
    @GetMapping("/{id}")
    public PeriodeIndisponible trouver(@PathVariable Long id) {
        return service.trouver(id);
    }


    /** 201 créé, 400 données invalides, 404 référence introuvable, 409 conflit, 503 service distant indisponible. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PeriodeIndisponible creer(@Valid @RequestBody PeriodeIndisponibleRequest req) {
        return service.creer(req);
    }

    /** 200 modifié, 400, 404, 409. */
    @PutMapping("/{id}")
    public PeriodeIndisponible modifier(@PathVariable Long id, @Valid @RequestBody PeriodeIndisponibleRequest req) {
        return service.modifier(id, req);
    }

    /** 204 supprimé, 404 introuvable. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }

    /** 204 : libère le véhicule (appelé par le service Maintenance quand l'intervention est terminée ou annulée). */
    @DeleteMapping("/par-source/{sourceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimerParSource(@PathVariable Long sourceId) {
        service.supprimerParSource(sourceId);
    }
}
