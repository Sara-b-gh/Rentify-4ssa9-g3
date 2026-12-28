package com.rentify.contrats.repository;

import com.rentify.contrats.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.*;
import java.util.*;

public interface EtatDesLieuxRepository extends JpaRepository<EtatDesLieux, Long> {
    boolean existsByContratIdAndType(Long contratId, TypeEtat type);
    List<EtatDesLieux> findByContratId(Long contratId);
}
