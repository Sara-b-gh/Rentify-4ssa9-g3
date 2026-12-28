package com.rentify.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rentify.notification.domain.TypeNotification;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Vérifie les gabarits d'email des événements ajoutés (flotte, infractions, maintenance). */
class EmailTemplatesTest {

    private final ObjectMapper mapper = new ObjectMapper();

    private EmailTemplates.Email email(String cle, String json) throws Exception {
        return EmailTemplates.pour(cle, mapper.readTree(json), "administrateur");
    }

    @Test
    void vehiculeAjoute_contientImmatriculationEtType() throws Exception {
        EmailTemplates.Email e = email("vehicule.ajoute",
                "{\"vehiculeId\":1,\"immatriculation\":\"123 TUN 4567\",\"marque\":\"Renault\",\"modele\":\"Clio\",\"kilometrage\":15000,\"statut\":\"DISPONIBLE\"}");
        assertEquals(TypeNotification.VEHICULE_AJOUTE, e.type());
        assertTrue(e.sujet().contains("123 TUN 4567"));
        assertTrue(e.corps().contains("Renault"));
    }

    @Test
    void vehiculeStatutModifie_contientAncienEtNouveauStatut() throws Exception {
        EmailTemplates.Email e = email("vehicule.statut.modifie",
                "{\"vehiculeId\":1,\"immatriculation\":\"123 TUN 4567\",\"ancienStatut\":\"DISPONIBLE\",\"nouveauStatut\":\"EN_MAINTENANCE\"}");
        assertEquals(TypeNotification.VEHICULE_STATUT_MODIFIE, e.type());
        assertTrue(e.corps().contains("DISPONIBLE") && e.corps().contains("EN_MAINTENANCE"));
    }

    @Test
    void infractionEnregistree_etInterventions() throws Exception {
        assertEquals(TypeNotification.INFRACTION_ENREGISTREE, email("infraction.enregistree",
                "{\"infractionId\":3,\"immatriculation\":\"123 TUN 4567\",\"lieu\":\"Tunis\",\"montant\":60.0}").type());
        assertEquals(TypeNotification.INTERVENTION_PLANIFIEE, email("intervention.planifiee",
                "{\"interventionId\":2,\"vehiculeId\":1,\"typeIntervention\":\"Vidange\"}").type());
        assertEquals(TypeNotification.INTERVENTION_ANNULEE, email("intervention.annulee",
                "{\"interventionId\":2,\"vehiculeId\":1}").type());
    }

    @Test
    void cleInconnue_retourneNull() throws Exception {
        assertNull(email("inconnu.evenement", "{}"));
    }
}
