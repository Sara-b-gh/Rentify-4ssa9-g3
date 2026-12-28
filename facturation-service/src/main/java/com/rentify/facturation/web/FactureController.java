package com.rentify.facturation.web;

import com.rentify.facturation.domain.*;
import com.rentify.facturation.dto.*;
import com.rentify.facturation.service.FactureService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.util.*;

/** API REST : Facture d'un contrat de location (montantTotal = location + pénalités). */
@RestController
@RequestMapping("/api/factures")
public class FactureController {

    private final FactureService service;

    public FactureController(FactureService service) {
        this.service = service;
    }

    /** 200 : liste complète. */
    @GetMapping
    public List<Facture> lister(@RequestHeader(value = "X-Client-Id", required = false) Long client) {
        // Un client ne reçoit que ses propres éléments
        return service.lister().stream()
                .filter(x -> client == null || client.equals(x.getClientId()))
                .toList();
    }

    /** POINT D'EXCELLENCE - 200 : résumé financier (réservé au personnel par le Gateway). */
    @GetMapping("/resume")
    public ResumeFinancierResponse resume() {
        return service.resume();
    }

    /** 200 trouvé, 404 introuvable. */
    @GetMapping("/{id}")
    public Facture trouver(@PathVariable Long id,
            @RequestHeader(value = "X-Client-Id", required = false) Long client) {
        verifierProprietaire(client, service.trouver(id).getClientId());
        return service.trouver(id);
    }


    /** 201 créé, 400 données invalides, 404 référence introuvable, 409 conflit, 503 service distant indisponible. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Facture creer(@Valid @RequestBody FactureRequest req) {
        return service.creer(req);
    }

    /** 204 supprimé, 404 introuvable. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }

    /** Montant total, déjà payé et reste à payer. */
    @GetMapping("/{id}/reste")
    public ResteAPayerResponse reste(@PathVariable Long id,
            @RequestHeader(value = "X-Client-Id", required = false) Long client) {
        verifierProprietaire(client, service.trouver(id).getClientId());
        return service.reste(id);
    }

    /** Un client n'accède qu'à SES données (en-tête posé par le Gateway ; absent = personnel ou appel interne). */
    private void verifierProprietaire(Long client, Long proprietaire) {
        if (client != null && !client.equals(proprietaire)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé");
        }
    }
}
