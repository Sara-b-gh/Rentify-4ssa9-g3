package com.rentify.flotte.web;

import com.rentify.flotte.domain.*;
import com.rentify.flotte.dto.*;
import com.rentify.flotte.service.VehiculeService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.util.*;

/** API REST : Véhicule du parc. */
@RestController
@RequestMapping("/api/vehicules")
public class VehiculeController {

    private final VehiculeService service;

    public VehiculeController(VehiculeService service) {
        this.service = service;
    }

    /** 200 : liste complète. */
    @GetMapping
    public List<Vehicule> lister() {
        return service.lister();
    }

    /** POINT D'EXCELLENCE - 200 : véhicules louables sur [debut, fin] (catégorie facultative), avec prix total ; 400 dates invalides. */
    @GetMapping("/disponibles")
    public List<VehiculeDisponibleResponse> disponibles(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin,
            @RequestParam(required = false) Long categorieId) {
        return service.rechercherDisponibles(debut, fin, categorieId);
    }

    /** 200 trouvé, 404 introuvable. */
    @GetMapping("/{id}")
    public Vehicule trouver(@PathVariable Long id) {
        return service.trouver(id);
    }


    /** 201 créé, 400 données invalides, 404 référence introuvable, 409 conflit, 503 service distant indisponible. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Vehicule creer(@Valid @RequestBody VehiculeRequest req) {
        return service.creer(req);
    }

    /** 200 modifié, 400, 404, 409. */
    @PutMapping("/{id}")
    public Vehicule modifier(@PathVariable Long id, @Valid @RequestBody VehiculeRequest req) {
        return service.modifier(id, req);
    }

    /** 204 supprimé, 404 introuvable. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }

    /** Disponibilité et prix journalier (appelé par le service Réservation). */
    @GetMapping("/{id}/disponibilite")
    public DisponibiliteResponse disponibilite(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        return service.disponibilite(id, debut, fin);
    }

    /** Véhicule par immatriculation (appelé par le service Infractions). */
    @GetMapping("/par-immatriculation/{immatriculation}")
    public Vehicule parImmatriculation(@PathVariable String immatriculation) {
        return service.parImmatriculation(immatriculation);
    }

    @PatchMapping("/{id}/statut")
    public Vehicule modifierStatut(@PathVariable Long id, @Valid @RequestBody StatutVehiculeRequest req) {
        return service.modifierStatut(id, req.statut());
    }
}
