package com.gilo.commun.erreur;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traduit les exceptions en réponses au format « Problem Details » (RFC 9457).
 * Les erreurs de validation des requêtes sont prises en charge par la classe parente.
 */
@RestControllerAdvice
public class GestionErreurs extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GestionErreurs.class);

    @ExceptionHandler(RessourceIntrouvableException.class)
    ProblemDetail introuvable(RessourceIntrouvableException e) {
        return probleme(HttpStatus.NOT_FOUND, "Ressource introuvable", e.getMessage());
    }

    @ExceptionHandler(AuthentificationRefuseeException.class)
    ProblemDetail authentification(AuthentificationRefuseeException e) {
        return probleme(HttpStatus.UNAUTHORIZED, "Authentification refusée", e.getMessage());
    }

    @ExceptionHandler(TropDeDemandesException.class)
    ProblemDetail tropDeDemandes(TropDeDemandesException e) {
        return probleme(HttpStatus.TOO_MANY_REQUESTS, "Trop de demandes", e.getMessage());
    }

    @ExceptionHandler({AccesRefuseException.class, AccessDeniedException.class})
    ProblemDetail accesRefuse(RuntimeException e) {
        return probleme(HttpStatus.FORBIDDEN, "Accès refusé", e.getMessage());
    }

    @ExceptionHandler(ConflitException.class)
    ProblemDetail conflit(ConflitException e) {
        return probleme(HttpStatus.CONFLICT, "Conflit", e.getMessage());
    }

    /** Contrainte d'unicité ou verrou optimiste : deux opérations simultanées sur le même objet. */
    @ExceptionHandler({org.springframework.dao.DataIntegrityViolationException.class,
            org.springframework.dao.OptimisticLockingFailureException.class})
    ProblemDetail concurrence(RuntimeException e) {
        LOG.warn("Conflit de concurrence : {}", e.getMessage());
        return probleme(HttpStatus.CONFLICT, "Conflit",
                "Une autre opération a modifié ces données en même temps. Rechargez puis réessayez.");
    }

    @ExceptionHandler({RegleMetierException.class, IllegalArgumentException.class})
    ProblemDetail regle(RuntimeException e) {
        return probleme(HttpStatus.UNPROCESSABLE_ENTITY, "Règle de gestion non respectée", e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail inattendu(Exception e) {
        LOG.error("Erreur inattendue", e);
        return probleme(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne",
                "Une erreur inattendue est survenue.");
    }

    private static ProblemDetail probleme(HttpStatus statut, String titre, String detail) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(statut, detail);
        p.setTitle(titre);
        return p;
    }
}
