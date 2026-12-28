package com.rentify.flotte.repository;

import com.rentify.flotte.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.*;
import java.util.*;

public interface PeriodeIndisponibleRepository extends JpaRepository<PeriodeIndisponible, Long> {
    boolean existsByVehiculeIdAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
            Long vehiculeId, LocalDate fin, LocalDate debut);
    void deleteBySourceId(Long sourceId);
}
