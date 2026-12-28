package com.rentify.maintenance.repository;

import com.rentify.maintenance.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.*;
import java.util.*;

public interface InterventionRepository extends JpaRepository<Intervention, Long> {
    @Query("""
           select count(i) > 0 from Intervention i
           where i.vehiculeId = :vehiculeId
             and i.statut = :statut
             and i.id <> :exclu
             and i.dateDebut <= :fin
             and i.dateFin >= :debut
           """)
    boolean existeChevauchement(@Param("vehiculeId") Long vehiculeId,
                                @Param("statut") StatutIntervention statut,
                                @Param("debut") LocalDate debut,
                                @Param("fin") LocalDate fin,
                                @Param("exclu") Long exclu);
}
