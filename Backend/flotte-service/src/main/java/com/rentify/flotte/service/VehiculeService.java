package com.rentify.flotte.service;

import com.rentify.flotte.domain.*;
import com.rentify.flotte.dto.*;
import com.rentify.flotte.event.EvenementPublisher;
import com.rentify.flotte.exception.*;
import com.rentify.flotte.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

/** Logique métier : Véhicule du parc. */
@Service
public class VehiculeService {

    private final VehiculeRepository repository;
    private final CategorieRepository categorieRepository;
    private final PeriodeIndisponibleRepository periodeRepository;
    private final EvenementPublisher publisher;   // événements RabbitMQ -> emails

    public VehiculeService(VehiculeRepository repository, CategorieRepository categorieRepository,
                           PeriodeIndisponibleRepository periodeRepository, EvenementPublisher publisher) {
        this.publisher = publisher;
        this.repository = repository;
        this.categorieRepository = categorieRepository;
        this.periodeRepository = periodeRepository;
    }

    @Transactional(readOnly = true)
    public List<Vehicule> lister() {
        return repository.findAll();
    }

    /** Liste les véhicules au statut disponible et sans période bloquante sur [debut, fin]. */
    @Transactional(readOnly = true)
    public List<Vehicule> listerDisponibles(LocalDate debut, LocalDate fin) {
        verifierDates(debut, fin);
        return repository.findByStatut(StatutVehicule.DISPONIBLE).stream()
                .filter(v -> !periodeRepository
                        .existsByVehiculeIdAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(v.getId(), fin, debut))
                .toList();
    }

    @Transactional(readOnly = true)
    public Vehicule trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Véhicule introuvable : " + id));
    }


    @Transactional
    public Vehicule creer(VehiculeRequest req) {
        verifier(req, null);
        Vehicule e = new Vehicule();
        appliquer(e, req);
        Vehicule saved = repository.save(e);
        // Email à l'administrateur : un véhicule a été ajouté à la flotte
        publisher.publier("vehicule.ajoute", EvenementPublisher.donnees(
                "vehiculeId", saved.getId(), "immatriculation", saved.getImmatriculation(),
                "marque", saved.getMarque(), "modele", saved.getModele(),
                "kilometrage", saved.getKilometrage(), "statut", String.valueOf(saved.getStatut())));
        return saved;
    }

    @Transactional
    public Vehicule modifier(Long id, VehiculeRequest req) {
        Vehicule courant = trouver(id);
        verifier(req, courant);
        StatutVehicule ancienStatut = courant.getStatut();
        appliquer(courant, req);
        Vehicule saved = repository.save(courant);
        // Email à l'administrateur : le statut du véhicule a changé (ex. DISPONIBLE -> EN_MAINTENANCE)
        if (ancienStatut != saved.getStatut()) {
            publisher.publier("vehicule.statut.modifie", EvenementPublisher.donnees(
                    "vehiculeId", saved.getId(), "immatriculation", saved.getImmatriculation(),
                    "marque", saved.getMarque(), "modele", saved.getModele(),
                    "ancienStatut", String.valueOf(ancienStatut), "nouveauStatut", String.valueOf(saved.getStatut())));
        }
        return saved;
    }

    @Transactional
    public Vehicule modifierStatut(Long id, StatutVehicule statut) {
        if (statut == null) {
            throw new BadRequestException("Le statut du véhicule est obligatoire");
        }
        Vehicule courant = trouver(id);
        courant.setStatut(statut);
        return repository.save(courant);
    }

    @Transactional
    public void supprimer(Long id) {
        repository.delete(trouver(id));
    }

    private void appliquer(Vehicule e, VehiculeRequest req) {
        e.setImmatriculation(req.immatriculation());
        e.setMarque(req.marque());
        e.setModele(req.modele());
        e.setKilometrage(req.kilometrage());
        e.setCategorieId(req.categorieId());
        if (req.statut() != null) { e.setStatut(req.statut()); }
    }

    /** Règles métier (400 / 404 / 409). "courant" vaut null à la création. */
    private void verifier(VehiculeRequest req, Vehicule courant) {
        if (!categorieRepository.existsById(req.categorieId())) {
            throw new NotFoundException("Catégorie introuvable : " + req.categorieId());
        }
        if (repository.existsByImmatriculationIgnoreCase(req.immatriculation())
                && (courant == null || !courant.getImmatriculation().equalsIgnoreCase(req.immatriculation()))) {
            throw new ConflictException("Immatriculation déjà utilisée : " + req.immatriculation());
        }
    }

    /** Utilisé par le service Réservation (OpenFeign) : le véhicule est-il libre sur [debut, fin] et à quel prix ? */
    @Transactional(readOnly = true)
    public DisponibiliteResponse disponibilite(Long id, LocalDate debut, LocalDate fin) {
        if (debut == null || fin == null || fin.isBefore(debut)) {
            throw new BadRequestException("Dates invalides : la date de fin doit suivre la date de début");
        }
        Vehicule v = trouver(id);
        Categorie c = categorieRepository.findById(v.getCategorieId())
                .orElseThrow(() -> new NotFoundException("Catégorie introuvable : " + v.getCategorieId()));
        boolean bloque = periodeRepository
                .existsByVehiculeIdAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(id, fin, debut);
        boolean libre = v.getStatut() == StatutVehicule.DISPONIBLE && !bloque;
        return new DisponibiliteResponse(libre, c.getTarifJournalier());
    }

    /** Recherche par immatriculation (utilisé par le service Infractions). */
    @Transactional(readOnly = true)
    public Vehicule parImmatriculation(String immatriculation) {
        return repository.findByImmatriculationIgnoreCase(immatriculation)
                .orElseThrow(() -> new NotFoundException("Aucun véhicule avec l'immatriculation : " + immatriculation));
    }

    /**
     * POINT D'EXCELLENCE : recherche des véhicules louables sur une période, avec le prix total.
     * Un seul appel remplace "tester la disponibilité véhicule par véhicule".
     */
    @Transactional(readOnly = true)
    public List<VehiculeDisponibleResponse> rechercherDisponibles(LocalDate debut, LocalDate fin, Long categorieId) {
        if (debut == null || fin == null || fin.isBefore(debut)) {
            throw new BadRequestException("Dates invalides : la date de fin doit suivre la date de début");
        }
        long jours = java.time.temporal.ChronoUnit.DAYS.between(debut, fin);   // même calcul que Réservation (fin - début)
        Map<Long, Categorie> categories = new HashMap<>();
        categorieRepository.findAll().forEach(c -> categories.put(c.getId(), c));
        List<VehiculeDisponibleResponse> resultat = new ArrayList<>();
        for (Vehicule v : repository.rechercherDisponibles(debut, fin, categorieId)) {
            Categorie c = categories.get(v.getCategorieId());
            double tarif = c == null || c.getTarifJournalier() == null ? 0.0 : c.getTarifJournalier();
            resultat.add(new VehiculeDisponibleResponse(v.getId(), v.getImmatriculation(), v.getMarque(),
                    v.getModele(), v.getKilometrage(), v.getCategorieId(), c == null ? null : c.getNom(),
                    tarif, jours, tarif * jours));
        }
        return resultat;
    }
    private void verifierDates(LocalDate debut, LocalDate fin) {
        if (debut == null || fin == null || fin.isBefore(debut)) {
            throw new BadRequestException("Dates invalides : la date de fin doit être postérieure ou égale à la date de début");
        }
    }

}
