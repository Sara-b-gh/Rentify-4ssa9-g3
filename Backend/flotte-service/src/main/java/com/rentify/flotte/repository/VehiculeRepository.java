package com.rentify.flotte.repository;

import com.rentify.flotte.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.*;
import java.util.*;

public interface VehiculeRepository extends JpaRepository<Vehicule, Long> {
    boolean existsByImmatriculationIgnoreCase(String immatriculation);
    Optional<Vehicule> findByImmatriculationIgnoreCase(String immatriculation);

    /**
     * Véhicules louables sur [debut, fin] : statut DISPONIBLE et aucune période d'indisponibilité
     * (maintenance, réservation...) qui chevauche ces dates. categorieId est facultatif (null = toutes).
     */
    @Query("select v from Vehicule v "
            + "where v.statut = com.rentify.flotte.domain.StatutVehicule.DISPONIBLE "
            + "and (:categorieId is null or v.categorieId = :categorieId) "
            + "and not exists (select p.id from PeriodeIndisponible p "
            + "where p.vehiculeId = v.id and p.dateDebut <= :fin and p.dateFin >= :debut) "
            + "order by v.id")
    List<Vehicule> rechercherDisponibles(@Param("debut") LocalDate debut,
                                         @Param("fin") LocalDate fin,
                                         @Param("categorieId") Long categorieId);
    List<Vehicule> findByStatut(StatutVehicule statut);
}
