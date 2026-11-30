package com.rentify.flotte.repository;

import com.rentify.flotte.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.*;
import java.util.*;

public interface VehiculeRepository extends JpaRepository<Vehicule, Long> {
    List<Vehicule> findByStatut(StatutVehicule statut);
    boolean existsByImmatriculationIgnoreCase(String immatriculation);
    Optional<Vehicule> findByImmatriculationIgnoreCase(String immatriculation);
}
