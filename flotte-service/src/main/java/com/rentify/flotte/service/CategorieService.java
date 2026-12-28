package com.rentify.flotte.service;

import com.rentify.flotte.domain.*;
import com.rentify.flotte.dto.*;
import com.rentify.flotte.exception.*;
import com.rentify.flotte.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

/** Logique métier : Catégorie de véhicules avec son tarif journalier. */
@Service
public class CategorieService {

    private final CategorieRepository repository;

    public CategorieService(CategorieRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Categorie> lister() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Categorie trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Catégorie introuvable : " + id));
    }


    @Transactional
    public Categorie creer(CategorieRequest req) {
        verifier(req, null);
        Categorie e = new Categorie();
        appliquer(e, req);
        Categorie saved = repository.save(e);
        return saved;
    }

    @Transactional
    public Categorie modifier(Long id, CategorieRequest req) {
        Categorie courant = trouver(id);
        verifier(req, courant);
        appliquer(courant, req);
        return repository.save(courant);
    }

    @Transactional
    public void supprimer(Long id) {
        repository.delete(trouver(id));
    }

    private void appliquer(Categorie e, CategorieRequest req) {
        e.setNom(req.nom());
        e.setTarifJournalier(req.tarifJournalier());
    }

    /** Règles métier (400 / 404 / 409). "courant" vaut null à la création. */
    private void verifier(CategorieRequest req, Categorie courant) {
        if (repository.existsByNomIgnoreCase(req.nom())
                && (courant == null || !courant.getNom().equalsIgnoreCase(req.nom()))) {
            throw new ConflictException("Une catégorie nommée « " + req.nom() + " » existe déjà");
        }
    }
}
