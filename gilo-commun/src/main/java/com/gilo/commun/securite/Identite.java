package com.gilo.commun.securite;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import com.gilo.commun.erreur.AccesRefuseException;

/**
 * Accès à l'utilisateur connecté, lu dans le jeton d'accès : claim « sub » (identifiant GILO)
 * et claim « roles ».
 */
public final class Identite {

    private Identite() {
    }

    public static UUID idCourant() {
        return UUID.fromString(jeton().getSubject());
    }

    /** Vrai si la requête porte un jeton d'accès valide (utile sur les routes publiques). */
    public static boolean estConnecte() {
        return SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken;
    }

    public static boolean aLeRole(String role) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getAuthorities().stream()
                .anyMatch(g -> g.getAuthority().equals("ROLE_" + role.toUpperCase()));
    }

    private static Jwt jeton() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a instanceof JwtAuthenticationToken t) {
            return t.getToken();
        }
        throw new AccesRefuseException("Utilisateur non authentifié");
    }
}
