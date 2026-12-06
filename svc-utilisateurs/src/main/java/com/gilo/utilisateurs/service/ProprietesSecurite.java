package com.gilo.utilisateurs.service;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Réglages de l'authentification (gilo.auth). Les secrets viennent de l'environnement, jamais du
 * code : cle-signature (JWK EC P-256 au format JSON, avec sa partie privée), secret-codes (HMAC
 * des codes envoyés) et cle-chiffrement-mfa (AES 256 bits en Base64).
 * journaliser-codes écrit chaque code envoyé dans les journaux du service (développement seulement).
 */
@ConfigurationProperties("gilo.auth")
public record ProprietesSecurite(String emetteur, String cleSignature, String secretCodes, String cleChiffrementMfa,
                                 Duration dureeJetonAcces, Duration dureeSession, Duration dureeCode,
                                 int codesParHeure, boolean journaliserCodes) {

    public ProprietesSecurite {
        if (dureeJetonAcces == null) dureeJetonAcces = Duration.ofMinutes(15);
        if (dureeSession == null) dureeSession = Duration.ofDays(30);
        if (dureeCode == null) dureeCode = Duration.ofMinutes(15);
        if (codesParHeure <= 0) codesParHeure = 5;
    }
}
