package com.rentify.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

import java.net.URI;

import static org.springframework.web.reactive.function.server.RequestPredicates.GET;

/** http://localhost:8080/ redirige vers le Swagger regroupant tous les microservices. */
@Configuration
public class AccueilConfig {

    @Bean
    public RouterFunction<ServerResponse> accueil() {
        return RouterFunctions.route(GET("/"),
                request -> ServerResponse.temporaryRedirect(URI.create("/swagger-ui.html")).build());
    }
}
