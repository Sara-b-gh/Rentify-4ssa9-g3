package com.rentify.facturation.repository;

import com.rentify.facturation.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.*;
import java.util.*;

public interface FactureRepository extends JpaRepository<Facture, Long> {
    boolean existsByContratId(Long contratId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from Facture f where f.id = :id")
    Optional<Facture> verrouiller(@Param("id") Long id);
}
