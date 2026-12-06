package com.gilo.commun.erreur;

/** L'action entre en conflit avec l'état actuel (doublon, élément déjà soldé…) : réponse 409. */
public class ConflitException extends RuntimeException {
    public ConflitException(String message) {
        super(message);
    }
}
