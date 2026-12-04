package com.rentify.eureka;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Serveur de découverte de services (Discovery Server / Registry).
 * Les microservices s'y enregistrent au démarrage ; dashboard : http://localhost:8761
 * Eureka est un annuaire, pas un proxy : aucune requête métier ne passe par lui.
 */
@SpringBootApplication
@EnableEurekaServer
public class EurekaServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(EurekaServerApplication.class, args);
    }
}
