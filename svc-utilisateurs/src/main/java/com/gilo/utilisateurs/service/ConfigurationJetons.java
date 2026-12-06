package com.gilo.utilisateurs.service;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;

/**
 * Émission et vérification des jetons dans ce service. Les autres services vérifient les jetons
 * avec les clés publiques (JWKS) ; celui-ci utilise directement sa propre clé.
 */
@Configuration
class ConfigurationJetons {

    @Bean
    JwtEncoder jwtEncoder(CleSignature cle) {
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(cle.privee())));
    }

    @Bean
    JwtDecoder jwtDecoder(CleSignature cle, ProprietesSecurite proprietes) {
        DefaultJWTProcessor<SecurityContext> processeur = new DefaultJWTProcessor<>();
        processeur.setJWSKeySelector(new JWSVerificationKeySelector<>(JWSAlgorithm.ES256,
                new ImmutableJWKSet<>(cle.publiques())));
        NimbusJwtDecoder decodeur = new NimbusJwtDecoder(processeur);
        decodeur.setJwtValidator(JwtValidators.createDefaultWithIssuer(proprietes.emetteur()));
        return decodeur;
    }

    /** Argon2id, paramètres recommandés par Spring Security (16 Mo de mémoire, 2 itérations). */
    @Bean
    PasswordEncoder encodeurMotsDePasse() {
        return Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }
}
