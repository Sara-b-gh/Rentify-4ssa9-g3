package com.rentify.contrats.service;

import com.rentify.contrats.domain.*;
import com.rentify.contrats.dto.*;
import com.rentify.contrats.exception.*;
import com.rentify.contrats.repository.*;
import com.rentify.contrats.client.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

/** Logique métier : État des lieux de départ ou de retour (2 par contrat au maximum). */
@Service
public class EtatDesLieuxService {

    private final EtatDesLieuxRepository repository;
    private final ContratRepository contratRepository;

    public EtatDesLieuxService(EtatDesLieuxRepository repository, ContratRepository contratRepository) {
        this.repository = repository;
        this.contratRepository = contratRepository;
    }

    @Transactional(readOnly = true)
    public List<EtatDesLieux> lister() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public EtatDesLieux trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("État des lieux introuvable : " + id));
    }


    @Transactional
    public EtatDesLieux creer(EtatDesLieuxRequest req) {
        verifier(req, null);
        EtatDesLieux e = new EtatDesLieux();
        appliquer(e, req);
        EtatDesLieux saved = repository.save(e);
        return saved;
    }

    @Transactional
    public EtatDesLieux modifier(Long id, EtatDesLieuxRequest req) {
        EtatDesLieux courant = trouver(id);
        verifier(req, courant);
        appliquer(courant, req);
        return repository.save(courant);
    }

    @Transactional
    public void supprimer(Long id) {
        repository.delete(trouver(id));
    }

    private void appliquer(EtatDesLieux e, EtatDesLieuxRequest req) {
        e.setContratId(req.contratId());
        e.setType(req.type());
        e.setCarburant(req.carburant());
        if (req.dommages() != null) { e.setDommages(req.dommages()); }
    }

    /** Règles métier (400 / 404 / 409). "courant" vaut null à la création. */
    private void verifier(EtatDesLieuxRequest req, EtatDesLieux courant) {
        if (!contratRepository.existsById(req.contratId())) {
            throw new NotFoundException("Contrat introuvable : " + req.contratId());
        }
        if (repository.existsByContratIdAndType(req.contratId(), req.type())
                && (courant == null || courant.getType() != req.type())) {
            throw new ConflictException("Un état des lieux « " + req.type() + " » existe déjà pour ce contrat");
        }
    }

    @Transactional(readOnly = true)
    public List<EtatDesLieux> listerParContrat(Long contratId) {
        return repository.findByContratId(contratId);
    }
}
