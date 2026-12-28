package com.rentify.contrats.domain;

import jakarta.persistence.*;
import java.time.*;

/** État des lieux de départ ou de retour (2 par contrat au maximum). */
@Entity
@Table(name = "etats_des_lieux")
public class EtatDesLieux {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long contratId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeEtat type;

    @Column(nullable = false)
    private String carburant;

    @Column
    private String dommages;

    public EtatDesLieux() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getContratId() { return contratId; }
    public void setContratId(Long contratId) { this.contratId = contratId; }
    public TypeEtat getType() { return type; }
    public void setType(TypeEtat type) { this.type = type; }
    public String getCarburant() { return carburant; }
    public void setCarburant(String carburant) { this.carburant = carburant; }
    public String getDommages() { return dommages; }
    public void setDommages(String dommages) { this.dommages = dommages; }
}
