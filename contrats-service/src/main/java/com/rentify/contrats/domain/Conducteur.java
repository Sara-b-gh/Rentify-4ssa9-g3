package com.rentify.contrats.domain;

import jakarta.persistence.*;
import java.time.*;

/** Conducteur autorisé d'un contrat (un seul principal). */
@Entity
@Table(name = "conducteurs")
public class Conducteur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long contratId;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String numeroPermis;

    @Column(nullable = false)
    private Boolean principal;

    public Conducteur() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getContratId() { return contratId; }
    public void setContratId(Long contratId) { this.contratId = contratId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getNumeroPermis() { return numeroPermis; }
    public void setNumeroPermis(String numeroPermis) { this.numeroPermis = numeroPermis; }
    public Boolean getPrincipal() { return principal; }
    public void setPrincipal(Boolean principal) { this.principal = principal; }
}
