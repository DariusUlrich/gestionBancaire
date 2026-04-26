package com.ennedibank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Point d'entrée principal de l'application ENNEDI-BANK
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
public class EnnediBankApplication {

    public static void main(String[] args) {
        SpringApplication.run(EnnediBankApplication.class, args);
    }
}
