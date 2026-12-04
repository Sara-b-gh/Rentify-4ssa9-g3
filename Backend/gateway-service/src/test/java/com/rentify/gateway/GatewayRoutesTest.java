package com.rentify.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Vérifie la réécriture de "servers" dans le document OpenAPI. */
class GatewayRoutesTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void reecrireServeurs_remplaceLesServeursParLePrefixeDuGateway() throws Exception {
        String json = "{\"openapi\":\"3.0.1\",\"servers\":[{\"url\":\"http://localhost:8081\"}],\"paths\":{}}";

        JsonNode resultat = mapper.readTree(GatewayRoutes.reecrireServeurs(mapper, json, "/flotte"));

        assertEquals("/flotte", resultat.get("servers").get(0).get("url").asText());
        assertEquals("3.0.1", resultat.get("openapi").asText());
    }

    @Test
    void reecrireServeurs_contenuNonJson_renvoyeTelQuel() {
        assertEquals("erreur", GatewayRoutes.reecrireServeurs(mapper, "erreur", "/flotte"));
    }
}
