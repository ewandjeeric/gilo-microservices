package com.gilo.commun.erreur;

/** Trop de tentatives ou d'envois de codes dans un délai court : réponse 429. */
public class TropDeDemandesException extends RuntimeException {
    public TropDeDemandesException(String message) {
        super(message);
    }
}
