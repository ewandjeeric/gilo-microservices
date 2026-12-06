package com.gilo.utilisateurs.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.gilo.commun.erreur.RegleMetierException;

class PolitiqueMotDePasseTest {

    @Test
    void motDePasseConforme() {
        assertDoesNotThrow(() -> PolitiqueMotDePasse.verifier("Gilo2026!", "+237690112233"));
    }

    @Test
    void tropCourtOuSansChiffre() {
        assertThrows(RegleMetierException.class, () -> PolitiqueMotDePasse.verifier("Gilo1"));
        assertThrows(RegleMetierException.class, () -> PolitiqueMotDePasse.verifier("SansChiffre"));
        assertThrows(RegleMetierException.class, () -> PolitiqueMotDePasse.verifier(null));
    }

    @Test
    void egalALIdentifiant() {
        assertThrows(RegleMetierException.class,
                () -> PolitiqueMotDePasse.verifier("+237690112233", "+237690112233"));
    }
}
