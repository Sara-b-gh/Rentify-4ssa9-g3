package com.rentify.flotte.web;

import com.rentify.flotte.domain.*;
import com.rentify.flotte.dto.*;
import com.rentify.flotte.service.CategorieService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.util.*;

/** API REST : Catégorie de véhicules avec son tarif journalier. */
@RestController
@RequestMapping("/api/categories")
public class CategorieController {

    private final CategorieService service;

    public CategorieController(CategorieService service) {
        this.service = service;
    }

    /** 200 : liste complète. */
    @GetMapping
    public List<Categorie> lister() {
        return service.lister();
    }

    /** 200 trouvé, 404 introuvable. */
    @GetMapping("/{id}")
    public Categorie trouver(@PathVariable Long id) {
        return service.trouver(id);
    }


    /** 201 créé, 400 données invalides, 404 référence introuvable, 409 conflit, 503 service distant indisponible. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Categorie creer(@Valid @RequestBody CategorieRequest req) {
        return service.creer(req);
    }

    /** 200 modifié, 400, 404, 409. */
    @PutMapping("/{id}")
    public Categorie modifier(@PathVariable Long id, @Valid @RequestBody CategorieRequest req) {
        return service.modifier(id, req);
    }

    /** 204 supprimé, 404 introuvable. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }
}
