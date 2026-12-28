package com.rentify.gateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Routes du Gateway : /flotte/**, /reservations/**, ... vers chaque microservice (le préfixe est retiré).
 * Les définitions OpenAPI (/v3/api-docs) sont réécrites pour que le bouton "Try it out" de
 * Swagger passe par le Gateway (http://localhost:8080/flotte/...) et non par le port du service.
 */
@Configuration
public class GatewayRoutes {

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder, GatewayProperties props, ObjectMapper mapper) {
        RouteLocatorBuilder.Builder routes = builder.routes();

        // 1) D'abord les routes des définitions OpenAPI (plus précises)
        for (Map.Entry<String, String> s : props.getServices().entrySet()) {
            String prefixe = "/" + s.getKey();
            routes.route(s.getKey() + "-api-docs", r -> r
                    .path(prefixe + "/v3/api-docs", prefixe + "/v3/api-docs/**")
                    .filters(f -> f.stripPrefix(1)
                            .modifyResponseBody(String.class, String.class,
                                    (exchange, body) -> Mono.just(reecrireServeurs(mapper, body, prefixe))))
                    .uri(s.getValue()));
        }
        // 2) Ensuite toutes les autres requêtes du service
        for (Map.Entry<String, String> s : props.getServices().entrySet()) {
            routes.route(s.getKey(), r -> r
                    .path("/" + s.getKey() + "/**")
                    .filters(f -> f.stripPrefix(1))
                    .uri(s.getValue()));
        }
        return routes.build();
    }

    /** Remplace "servers" du document OpenAPI par le préfixe du Gateway (ex. /flotte). */
    static String reecrireServeurs(ObjectMapper mapper, String body, String prefixe) {
        try {
            ObjectNode racine = (ObjectNode) mapper.readTree(body);
            ArrayNode serveurs = mapper.createArrayNode();
            serveurs.addObject().put("url", prefixe).put("description", "Via le Gateway (8080)");
            racine.set("servers", serveurs);
            // Bouton "Authorize" dans Swagger pour tous les services : le Gateway exige un token
            racine.withObject("/components/securitySchemes").putObject("bearerAuth")
                    .put("type", "http").put("scheme", "bearer").put("bearerFormat", "JWT");
            racine.putArray("security").addObject().putArray("bearerAuth");
            return mapper.writeValueAsString(racine);
        } catch (Exception e) {
            return body;   // pas du JSON (ex. erreur 503) : on renvoie tel quel
        }
    }
}
