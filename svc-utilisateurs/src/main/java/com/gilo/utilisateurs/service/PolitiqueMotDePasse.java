package com.gilo.utilisateurs.service;

import com.gilo.commun.erreur.RegleMetierException;

/** Politique du cahier des charges : 8 caractères minimum dont au moins un chiffre, différent de l'identifiant. */
public final class PolitiqueMotDePasse {

    private PolitiqueMotDePasse() {
    }

    public static void verifier(String motDePasse, String... identifiants) {
        if (motDePasse == null || motDePasse.length() < 8 || motDePasse.length() > 128) {
            throw new RegleMetierException("Le mot de passe doit contenir entre 8 et 128 caractères");
        }
        if (motDePasse.chars().noneMatch(Character::isDigit)) {
            throw new RegleMetierException("Le mot de passe doit contenir au moins un chiffre");
        }
        for (String id : identifiants) {
            if (id != null && motDePasse.equalsIgnoreCase(id)) {
                throw new RegleMetierException("Le mot de passe ne doit pas être votre identifiant");
            }
        }
    }
}
