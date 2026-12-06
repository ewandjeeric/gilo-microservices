package com.gilo.commun.securite;

import java.util.Collection;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Chaque micro-service est un serveur de ressources : il vérifie lui-même le jeton d'accès émis
 * par le service Utilisateurs et authentification (signature par la clé publique, émetteur,
 * expiration), même si la passerelle l'a déjà contrôlé (défense en profondeur). Le claim
 * « roles » devient des autorités ROLE_*.
 */
@Configuration
@EnableMethodSecurity
public class ConfigurationSecurite {

    /** Routes ouvertes sans jeton, propres à chaque service (gilo.securite.routes-publiques). */
    @Value("${gilo.securite.routes-publiques:}")
    private List<String> routesPubliques;

    @Bean
    SecurityFilterChain filtreSecurite(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> {
                routesPubliques.stream().filter(r -> !r.isBlank()).forEach(r -> auth.requestMatchers(r).permitAll());
                auth.requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                    .requestMatchers("/actuator/**").hasRole("ADMINISTRATEUR")
                    .requestMatchers("/api/**").authenticated()
                    .anyRequest().denyAll();
            })
            .oauth2ResourceServer(o -> o.jwt(jwt -> jwt.jwtAuthenticationConverter(new ConvertisseurJeton())));
        return http.build();
    }

    /** Lit le claim « roles » des jetons GILO. */
    public static class ConvertisseurJeton implements Converter<Jwt, AbstractAuthenticationToken> {
        @Override
        public AbstractAuthenticationToken convert(Jwt jwt) {
            return new JwtAuthenticationToken(jwt, roles(jwt), jwt.getSubject());
        }

        static Collection<GrantedAuthority> roles(Jwt jwt) {
            List<String> roles = jwt.getClaimAsStringList("roles");
            if (roles == null) {
                return List.of();
            }
            return roles.stream()
                    .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r.toUpperCase()))
                    .toList();
        }
    }
}
