package com.gilo.commun.erreur;

/** Identifiants, code ou jeton invalides : réponse 401, sans dire lequel était faux. */
public class AuthentificationRefuseeException extends RuntimeException {
    public AuthentificationRefuseeException(String message) {
        super(message);
    }
}
