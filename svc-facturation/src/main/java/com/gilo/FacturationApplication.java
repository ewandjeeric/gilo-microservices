package com.gilo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** Service Facturation : factures, paiements, reçus, quittances, rappels et relances. Placé dans le package com.gilo pour inclure la bibliothèque gilo-commun. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class FacturationApplication {

    public static void main(String[] args) {
        SpringApplication.run(FacturationApplication.class, args);
    }
}
