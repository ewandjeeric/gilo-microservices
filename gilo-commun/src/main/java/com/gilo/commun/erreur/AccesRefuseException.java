package com.gilo.commun.erreur;

/** L'utilisateur est authentifié mais n'a pas le droit d'agir sur cette ressource : réponse 403. */
public class AccesRefuseException extends RuntimeException {
    public AccesRefuseException(String message) {
        super(message);
    }
}
