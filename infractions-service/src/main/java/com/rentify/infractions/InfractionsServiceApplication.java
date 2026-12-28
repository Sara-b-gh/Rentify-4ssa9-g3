package com.rentify.infractions;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/** Point d'entrée du microservice Infractions. */
@SpringBootApplication
@EnableFeignClients
public class InfractionsServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(InfractionsServiceApplication.class, args);
    }
}
