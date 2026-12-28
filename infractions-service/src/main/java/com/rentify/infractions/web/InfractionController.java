package com.rentify.infractions.web;

import com.rentify.infractions.domain.*;
import com.rentify.infractions.dto.*;
import com.rentify.infractions.repository.IdentificationConducteurRepository;
import com.rentify.infractions.service.InfractionService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.util.*;

/** API REST : Infraction (radar, stationnement...) relevée sur un véhicule. */
@RestController
@RequestMapping("/api/infractions")
public class InfractionController {

    private final InfractionService service;

    private final IdentificationConducteurRepository identifications;   // qui conduisait ?

    public InfractionController(InfractionService service, IdentificationConducteurRepository identifications) {
        this.service = service;
        this.identifications = identifications;
    }

    /**
     * 200 : liste complète pour le personnel.
     * Un client (en-tête X-Client-Id posé par le Gateway) ne reçoit que les infractions
     * pour lesquelles il a été identifié comme conducteur.
     */
    @GetMapping
    public List<Infraction> lister(@RequestHeader(value = "X-Client-Id", required = false) Long client) {
        if (client == null) {
            return service.lister();
        }
        return service.lister().stream()
                .filter(i -> identifications.findByInfractionId(i.getId())
                        .map(x -> client.equals(x.getConducteurId()))
                        .orElse(false))
                .toList();
    }

    /** 200 trouvé, 404 introuvable. */
    /** POINT D'EXCELLENCE - 200 : statistiques des infractions (total, montants, par statut, par lieu). */
    @GetMapping("/statistiques")
    public StatistiquesInfractionsResponse statistiques() {
        return service.statistiques();
    }

    @GetMapping("/{id}")
    public Infraction trouver(@PathVariable Long id) {
        return service.trouver(id);
    }


    /** 201 créé, 400 données invalides, 404 référence introuvable, 409 conflit, 503 service distant indisponible. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Infraction creer(@Valid @RequestBody InfractionRequest req) {
        return service.creer(req);
    }

    /** 200 modifié, 400, 404, 409. */
    @PutMapping("/{id}")
    public Infraction modifier(@PathVariable Long id, @Valid @RequestBody InfractionRequest req) {
        return service.modifier(id, req);
    }

    /** 204 supprimé, 404 introuvable. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }

    /** Infractions d'un véhicule (par immatriculation). */
    @GetMapping("/par-immatriculation/{immatriculation}")
    public List<Infraction> parImmatriculation(@PathVariable String immatriculation) {
        return service.listerParImmatriculation(immatriculation);
    }

    /** Identifie automatiquement le conducteur : 201, 404, 409 déjà identifiée, 503 service distant indisponible. */
    @PostMapping("/{id}/identifier")
    @ResponseStatus(HttpStatus.CREATED)
    public IdentificationConducteur identifier(@PathVariable Long id) {
        return service.identifier(id);
    }
}
