package com.rentify.notification.domain;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Historique des emails envoyés (ou en échec) : preuve de l'envoi de chaque facture. */
@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)   // colonne VARCHAR (pas ENUM MySQL) : on peut ajouter des types sans migration
    @Column(nullable = false, length = 40)
    private TypeNotification type;

    /** Références par identifiant uniquement (DDD) : pas de lien direct avec les autres bases. */
    @Column private Long clientId;
    @Column private Long paiementId;
    @Column private Long factureId;

    /** Clé anti-doublon d'un événement RabbitMQ (type:id:horodatage). */
    @Column private String cle;

    @Column private String destinataire;
    @Column(nullable = false) private String sujet;
    @Column(nullable = false, length = 10000) private String corps;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private StatutNotification statut;

    @Column(length = 1000) private String erreur;
    @Column private LocalDateTime dateEnvoi = LocalDateTime.now();

    public Notification() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public TypeNotification getType() { return type; }
    public void setType(TypeNotification type) { this.type = type; }
    public Long getClientId() { return clientId; }
    public void setClientId(Long clientId) { this.clientId = clientId; }
    public Long getPaiementId() { return paiementId; }
    public void setPaiementId(Long paiementId) { this.paiementId = paiementId; }
    public Long getFactureId() { return factureId; }
    public void setFactureId(Long factureId) { this.factureId = factureId; }
    public String getCle() { return cle; }
    public void setCle(String cle) { this.cle = cle; }
    public String getDestinataire() { return destinataire; }
    public void setDestinataire(String destinataire) { this.destinataire = destinataire; }
    public String getSujet() { return sujet; }
    public void setSujet(String sujet) { this.sujet = sujet; }
    public String getCorps() { return corps; }
    public void setCorps(String corps) { this.corps = corps; }
    public StatutNotification getStatut() { return statut; }
    public void setStatut(StatutNotification statut) { this.statut = statut; }
    public String getErreur() { return erreur; }
    public void setErreur(String erreur) { this.erreur = erreur; }
    public LocalDateTime getDateEnvoi() { return dateEnvoi; }
    public void setDateEnvoi(LocalDateTime dateEnvoi) { this.dateEnvoi = dateEnvoi; }
}
