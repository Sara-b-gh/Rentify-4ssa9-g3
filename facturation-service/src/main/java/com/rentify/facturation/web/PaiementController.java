package com.rentify.facturation.web;

import com.rentify.facturation.domain.*;
import com.rentify.facturation.dto.*;
import com.rentify.facturation.service.PaiementService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.rentify.facturation.service.FactureService;

import java.time.*;
import java.util.*;

/** API REST : Paiement partiel ou total d'une facture. */
@RestController
@RequestMapping("/api/paiements")
public class PaiementController {

    private final PaiementService service;

    private final FactureService factures;   // pour connaître le propriétaire d'une facture

    public PaiementController(PaiementService service, FactureService factures) {
        this.service = service;
        this.factures = factures;
    }

    /** 200 : liste complète. */
    @GetMapping
    public List<Paiement> lister() {
        return service.lister();
    }

    /** 200 trouvé, 404 introuvable. */
    @GetMapping("/{id}")
    public Paiement trouver(@PathVariable Long id) {
        return service.trouver(id);
    }


    /** 201 créé, 400 données invalides, 404 référence introuvable, 409 conflit, 503 service distant indisponible. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Paiement creer(@Valid @RequestBody PaiementRequest req,
            @RequestHeader(value = "X-Client-Id", required = false) Long client) {
        if (client != null) {
            verifierProprietaire(client, factures.trouver(req.factureId()).getClientId());
        }
        return service.creer(req);
    }

    /** Paiements d'une facture. */
    @GetMapping("/par-facture/{factureId}")
    public List<Paiement> parFacture(@PathVariable Long factureId,
            @RequestHeader(value = "X-Client-Id", required = false) Long client) {
        if (client != null) {
            verifierProprietaire(client, factures.trouver(factureId).getClientId());
        }
        return service.listerParFacture(factureId);
    }

    /** Un client n'accède qu'à SES données (en-tête posé par le Gateway ; absent = personnel ou appel interne). */
    private void verifierProprietaire(Long client, Long proprietaire) {
        if (client != null && !client.equals(proprietaire)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé");
        }
    }
}
