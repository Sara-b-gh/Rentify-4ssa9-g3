package com.rentify.contrats.repository;

import com.rentify.contrats.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.*;
import java.util.*;

public interface ConducteurRepository extends JpaRepository<Conducteur, Long> {
    boolean existsByContratIdAndPrincipalTrue(Long contratId);
    boolean existsByContratIdAndUserId(Long contratId, Long userId);
    List<Conducteur> findByContratId(Long contratId);
}
