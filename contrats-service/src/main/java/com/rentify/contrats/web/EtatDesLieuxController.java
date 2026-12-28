package com.rentify.contrats.web;

import com.rentify.contrats.domain.*;
import com.rentify.contrats.dto.*;
import com.rentify.contrats.service.EtatDesLieuxService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.util.*;

/** API REST : État des lieux de départ ou de retour (2 par contrat au maximum). */
@RestController
@RequestMapping("/api/etats-des-lieux")
public class EtatDesLieuxController {

    private final EtatDesLieuxService service;

    public EtatDesLieuxController(EtatDesLieuxService service) {
        this.service = service;
    }

    /** 200 : liste complète. */
    @GetMapping
    public List<EtatDesLieux> lister() {
        return service.lister();
    }

    /** 200 trouvé, 404 introuvable. */
    @GetMapping("/{id}")
    public EtatDesLieux trouver(@PathVariable Long id) {
        return service.trouver(id);
    }


    /** 201 créé, 400 données invalides, 404 référence introuvable, 409 conflit, 503 service distant indisponible. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EtatDesLieux creer(@Valid @RequestBody EtatDesLieuxRequest req) {
        return service.creer(req);
    }

    /** 200 modifié, 400, 404, 409. */
    @PutMapping("/{id}")
    public EtatDesLieux modifier(@PathVariable Long id, @Valid @RequestBody EtatDesLieuxRequest req) {
        return service.modifier(id, req);
    }

    /** 204 supprimé, 404 introuvable. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }

    /** États des lieux d'un contrat. */
    @GetMapping("/par-contrat/{contratId}")
    public List<EtatDesLieux> parContrat(@PathVariable Long contratId) {
        return service.listerParContrat(contratId);
    }
}
