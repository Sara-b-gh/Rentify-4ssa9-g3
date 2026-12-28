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

/** Logique métier : Conducteur autorisé d'un contrat (un seul principal). */
@Service
public class ConducteurService {

    private final ConducteurRepository repository;
    private final ContratRepository contratRepository;
    private final UtilisateurClient utilisateurClient;

    public ConducteurService(ConducteurRepository repository, ContratRepository contratRepository, UtilisateurClient utilisateurClient) {
        this.repository = repository;
        this.contratRepository = contratRepository;
        this.utilisateurClient = utilisateurClient;
    }

    @Transactional(readOnly = true)
    public List<Conducteur> lister() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Conducteur trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Conducteur introuvable : " + id));
    }


    @Transactional
    public Conducteur creer(ConducteurRequest req) {
        verifier(req, null);
        Conducteur e = new Conducteur();
        appliquer(e, req);
        // Appels RÉELS au service Utilisateurs : compte actif et permis valide
        UtilisateurDto u = AppelDistant.appeler("utilisateurs-service", "Utilisateur",
                () -> utilisateurClient.trouver(req.userId()));
        if (!Boolean.TRUE.equals(u.actif())) {
            throw new ConflictException("Le compte de l'utilisateur est désactivé");
        }
        PermisDto p = AppelDistant.appeler("utilisateurs-service", "Permis de conduire",
                () -> utilisateurClient.permis(req.userId()));
        if (!Boolean.TRUE.equals(p.valide())) {
            throw new ConflictException("Le permis de conduire est expiré");
        }
        e.setNumeroPermis(p.numero());
        Conducteur saved = repository.save(e);
        return saved;
    }

    @Transactional
    public void supprimer(Long id) {
        repository.delete(trouver(id));
    }

    private void appliquer(Conducteur e, ConducteurRequest req) {
        e.setContratId(req.contratId());
        e.setUserId(req.userId());
        e.setPrincipal(req.principal());
    }

    /** Règles métier (400 / 404 / 409). "courant" vaut null à la création. */
    private void verifier(ConducteurRequest req, Conducteur courant) {
        if (!contratRepository.existsById(req.contratId())) {
            throw new NotFoundException("Contrat introuvable : " + req.contratId());
        }
        if (courant == null && repository.existsByContratIdAndUserId(req.contratId(), req.userId())) {
            throw new ConflictException("Ce conducteur est déjà ajouté au contrat");
        }
        boolean devientPrincipal = Boolean.TRUE.equals(req.principal())
                && (courant == null || !Boolean.TRUE.equals(courant.getPrincipal()));
        if (devientPrincipal && repository.existsByContratIdAndPrincipalTrue(req.contratId())) {
            throw new ConflictException("Ce contrat a déjà un conducteur principal");
        }
    }

    @Transactional(readOnly = true)
    public List<Conducteur> listerParContrat(Long contratId) {
        return repository.findByContratId(contratId);
    }
}
