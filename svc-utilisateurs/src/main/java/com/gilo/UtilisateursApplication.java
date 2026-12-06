package com.gilo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Service Utilisateurs et authentification : comptes, connexion, jetons, MFA, profils et
 * collaborateurs. Placé dans le package com.gilo pour inclure la bibliothèque gilo-commun.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class UtilisateursApplication {

    public static void main(String[] args) {
        SpringApplication.run(UtilisateursApplication.class, args);
    }
}
