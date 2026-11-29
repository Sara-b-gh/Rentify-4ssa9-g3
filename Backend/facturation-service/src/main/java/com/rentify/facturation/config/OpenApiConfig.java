
package com.rentify.facturation.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI facturationOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Rentify - Facturation API")
                        .description("Gestion des factures, paiements et penalites")
                        .version("1.0.0"))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Rentify API Gateway")
                ));
    }
}
