package com.rentify.infractions.repository;

import com.rentify.infractions.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.*;
import java.util.*;

public interface IdentificationConducteurRepository extends JpaRepository<IdentificationConducteur, Long> {
    boolean existsByInfractionId(Long infractionId);
    Optional<IdentificationConducteur> findByInfractionId(Long infractionId);
}
