package com.rentify.contrats.web;

import com.rentify.contrats.domain.*;
import com.rentify.contrats.dto.*;
import com.rentify.contrats.service.ContratService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.util.*;

/** API REST : Contrat de location issu d'une réservation. */
@RestController
@RequestMapping("/api/contrats")
public class ContratController {

    private final ContratService service;

    public ContratController(ContratService service) {
        this.service = service;
    }

    /** 200 : liste complète. */
    @GetMapping
    public List<Contrat> lister(@RequestHeader(value = "X-Client-Id", required = false) Long client) {
        // Un client ne reçoit que ses propres éléments
        return service.lister().stream()
                .filter(x -> client == null || client.equals(x.getClientId()))
                .toList();
    }

    /** 200 trouvé, 404 introuvable. */
    @GetMapping("/{id}")
    public Contrat trouver(@PathVariable Long id,
            @RequestHeader(value = "X-Client-Id", required = false) Long client) {
        verifierProprietaire(client, service.trouver(id).getClientId());
        return service.trouver(id);
    }


    /** 201 créé, 400 données invalides, 404 référence introuvable, 409 conflit, 503 service distant indisponible. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Contrat creer(@Valid @RequestBody ContratRequest req) {
        return service.creer(req);
    }

    /** 204 supprimé, 404 introuvable. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }

    /** 200 clôturé, 400 kilométrage incorrect, 404, 409 déjà clôturé. */
    @PutMapping("/{id}/cloturer")
    public Contrat cloturer(@PathVariable Long id, @RequestParam Integer kmRetour,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateRetour) {
        return service.cloturer(id, kmRetour, dateRetour);
    }

    /** Contrat du véhicule à une date/heure donnée : 200 ou 404 (appelé par le service Infractions). */
    @GetMapping("/actif")
    public Contrat actif(@RequestParam Long vehiculeId,
                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateHeure) {
        return service.contratPour(vehiculeId, dateHeure);
    }

    /** Un client n'accède qu'à SES données (en-tête posé par le Gateway ; absent = personnel ou appel interne). */
    private void verifierProprietaire(Long client, Long proprietaire) {
        if (client != null && !client.equals(proprietaire)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé");
        }
    }
}
