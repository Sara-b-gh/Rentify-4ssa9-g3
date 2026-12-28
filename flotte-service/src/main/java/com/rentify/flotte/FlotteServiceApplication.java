package com.rentify.flotte;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;


/** Point d'entrée du microservice Flotte. */
@SpringBootApplication

public class FlotteServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(FlotteServiceApplication.class, args);
    }
}
