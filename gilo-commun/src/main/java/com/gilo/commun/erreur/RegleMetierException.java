package com.gilo.commun.erreur;

/** Demande bien formée mais contraire à une règle de gestion : réponse 422. */
public class RegleMetierException extends RuntimeException {
    public RegleMetierException(String message) {
        super(message);
    }
}
