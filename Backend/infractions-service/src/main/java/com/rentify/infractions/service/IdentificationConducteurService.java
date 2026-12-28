package com.rentify.infractions.service;

import com.rentify.infractions.domain.*;
import com.rentify.infractions.dto.*;
import com.rentify.infractions.exception.*;
import com.rentify.infractions.repository.*;
import com.rentify.infractions.client.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

/** Logique métier : Conducteur identifié pour une infraction (0 ou 1 par infraction). */
@Service
public class IdentificationConducteurService {

    private final IdentificationConducteurRepository repository;

    public IdentificationConducteurService(IdentificationConducteurRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<IdentificationConducteur> lister() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public IdentificationConducteur trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Identification introuvable : " + id));
    }


    private void appliquer(IdentificationConducteur e, IdentificationConducteurRequest req) {
        e.setInfractionId(req.infractionId());
        e.setContratId(req.contratId());
        e.setConducteurId(req.conducteurId());
    }

    /** Règles métier (400 / 404 / 409). "courant" vaut null à la création. */
    private void verifier(IdentificationConducteurRequest req, IdentificationConducteur courant) {
    }

    /** Identification d'une infraction (utilisé par le service Facturation). */
    @Transactional(readOnly = true)
    public IdentificationConducteur parInfraction(Long infractionId) {
        return repository.findByInfractionId(infractionId)
                .orElseThrow(() -> new NotFoundException("Aucune identification pour l'infraction : " + infractionId));
    }
}
