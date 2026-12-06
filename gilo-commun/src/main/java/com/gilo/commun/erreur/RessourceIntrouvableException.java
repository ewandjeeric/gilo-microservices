package com.gilo.commun.erreur;

/** Ressource absente ou invisible pour l'utilisateur : réponse 404. */
public class RessourceIntrouvableException extends RuntimeException {
    public RessourceIntrouvableException(String message) {
        super(message);
    }
}
