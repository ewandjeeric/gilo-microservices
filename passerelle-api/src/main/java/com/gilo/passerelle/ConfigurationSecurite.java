package com.gilo.passerelle;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Première vérification des jetons : signature (clé publique du service d'authentification),
 * émetteur et expiration. Une requête sans jeton valide n'atteint aucun service. Chaque service
 * vérifie de nouveau le jeton et contrôle les droits fins (propriété du logement, rôle).
 */
@Configuration
@EnableWebFluxSecurity
class ConfigurationSecurite {

    @Bean
    SecurityWebFilterChain filtres(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .authorizeExchange(e -> e
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers("/api/v1/auth/**", "/.well-known/jwks.json",
                                "/api/v1/logements/partage/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
                        .pathMatchers("/api/v1/**").authenticated()
                        .anyExchange().denyAll())
                .oauth2ResourceServer(o -> o.jwt(j -> { }))
                .build();
    }
}
