package com.rentify.flotte.service;

import com.rentify.flotte.domain.*;
import com.rentify.flotte.dto.*;
import com.rentify.flotte.exception.*;
import com.rentify.flotte.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

/** Logique métier : Période pendant laquelle un véhicule n'est pas louable. */
@Service
public class PeriodeIndisponibleService {

    private final PeriodeIndisponibleRepository repository;
    private final VehiculeRepository vehiculeRepository;

    public PeriodeIndisponibleService(PeriodeIndisponibleRepository repository, VehiculeRepository vehiculeRepository) {
        this.repository = repository;
        this.vehiculeRepository = vehiculeRepository;
    }

    @Transactional(readOnly = true)
    public List<PeriodeIndisponible> lister() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public PeriodeIndisponible trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Période introuvable : " + id));
    }


    @Transactional
    public PeriodeIndisponible creer(PeriodeIndisponibleRequest req) {
        verifier(req, null);
        PeriodeIndisponible e = new PeriodeIndisponible();
        appliquer(e, req);
        PeriodeIndisponible saved = repository.save(e);
        return saved;
    }

    @Transactional
    public PeriodeIndisponible modifier(Long id, PeriodeIndisponibleRequest req) {
        PeriodeIndisponible courant = trouver(id);
        verifier(req, courant);
        appliquer(courant, req);
        return repository.save(courant);
    }

    @Transactional
    public void supprimer(Long id) {
        repository.delete(trouver(id));
    }

    private void appliquer(PeriodeIndisponible e, PeriodeIndisponibleRequest req) {
        e.setVehiculeId(req.vehiculeId());
        e.setDateDebut(req.dateDebut());
        e.setDateFin(req.dateFin());
        e.setMotif(req.motif());
        if (req.sourceId() != null) { e.setSourceId(req.sourceId()); }
    }

    /** Règles métier (400 / 404 / 409). "courant" vaut null à la création. */
    private void verifier(PeriodeIndisponibleRequest req, PeriodeIndisponible courant) {
        if (req.dateFin().isBefore(req.dateDebut())) {
            throw new BadRequestException("La date de fin doit être postérieure ou égale à la date de début");
        }
        if (!vehiculeRepository.existsById(req.vehiculeId())) {
            throw new NotFoundException("Véhicule introuvable : " + req.vehiculeId());
        }
    }

    /** Supprime les périodes créées par une source (ex. une intervention de Maintenance). Sans erreur s'il n'y en a pas. */
    @Transactional
    public void supprimerParSource(Long sourceId) {
        repository.deleteBySourceId(sourceId);
    }
}
