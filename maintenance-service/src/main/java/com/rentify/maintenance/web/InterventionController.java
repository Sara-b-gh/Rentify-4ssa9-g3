package com.rentify.maintenance.web;

import com.rentify.maintenance.domain.*;
import com.rentify.maintenance.dto.*;
import com.rentify.maintenance.service.InterventionService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.util.*;

/** API REST : Intervention de maintenance sur un véhicule, réalisée par un technicien. */
@RestController
@RequestMapping("/api/interventions")
public class InterventionController {

    private final InterventionService service;

    public InterventionController(InterventionService service) {
        this.service = service;
    }

    /** 200 : liste complète. */
    @GetMapping
    public List<Intervention> lister() {
        return service.lister();
    }

    /** 200 trouvé, 404 introuvable. */
    /** POINT D'EXCELLENCE - 200 : statistiques de maintenance (coûts, par véhicule, par statut). */
    @GetMapping("/statistiques")
    public StatistiquesMaintenanceResponse statistiques() {
        return service.statistiques();
    }

    @GetMapping("/{id}")
    public Intervention trouver(@PathVariable Long id) {
        return service.trouver(id);
    }


    /** 201 créé, 400 données invalides, 404 référence introuvable, 409 conflit, 503 service distant indisponible. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Intervention creer(@Valid @RequestBody InterventionRequest req) {
        return service.creer(req);
    }

    /** 200 modifiée, 400, 404, 409 statut ou chevauchement. */
    @PutMapping("/{id}")
    public Intervention modifier(@PathVariable Long id, @Valid @RequestBody InterventionRequest req) {
        return service.modifier(id, req);
    }

    /** 204 supprimée, 404. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }

    /** 200 terminée, 400 coût invalide, 404, 409 statut incorrect. */
    @PutMapping("/{id}/terminer")
    public Intervention terminer(@PathVariable Long id, @RequestParam Double cout) {
        return service.terminer(id, cout);
    }

    /** 200 annulée, 404, 409. */
    @PutMapping("/{id}/annuler")
    public Intervention annuler(@PathVariable Long id) {
        return service.annuler(id);
    }
}
