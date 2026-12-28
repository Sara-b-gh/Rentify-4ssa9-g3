package com.rentify.infractions.web;

import com.rentify.infractions.domain.*;
import com.rentify.infractions.dto.*;
import com.rentify.infractions.service.IdentificationConducteurService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.util.*;

/** API REST : Conducteur identifié pour une infraction (0 ou 1 par infraction). */
@RestController
@RequestMapping("/api/identifications")
public class IdentificationConducteurController {

    private final IdentificationConducteurService service;

    public IdentificationConducteurController(IdentificationConducteurService service) {
        this.service = service;
    }

    /** 200 : liste complète. */
    @GetMapping
    public List<IdentificationConducteur> lister() {
        return service.lister();
    }

    /** 200 trouvé, 404 introuvable. */
    @GetMapping("/{id}")
    public IdentificationConducteur trouver(@PathVariable Long id) {
        return service.trouver(id);
    }


    /** Identification d'une infraction : 200 ou 404 (appelé par le service Facturation). */
    @GetMapping("/par-infraction/{infractionId}")
    public IdentificationConducteur parInfraction(@PathVariable Long infractionId) {
        return service.parInfraction(infractionId);
    }
}
