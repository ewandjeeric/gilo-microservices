package com.gilo.utilisateurs.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.gilo.commun.erreur.RegleMetierException;
import com.gilo.utilisateurs.service.InscriptionService.Canal;

class CanalInscriptionTest {

    private static final String TEL = "+237690112233";
    private static final String MAIL = "eric@exemple.cm";

    @Test
    void canalDemande() {
        assertEquals(MAIL, InscriptionService.destination(Canal.EMAIL, TEL, MAIL));
        assertEquals(TEL, InscriptionService.destination(Canal.SMS, TEL, MAIL));
    }

    @Test
    void sansCanalLeTelephoneEstPrefere() {
        assertEquals(TEL, InscriptionService.destination(null, TEL, MAIL));
        assertEquals(MAIL, InscriptionService.destination(null, null, MAIL));
    }

    @Test
    void contactManquantPourLeCanal() {
        assertThrows(RegleMetierException.class, () -> InscriptionService.destination(Canal.EMAIL, TEL, null));
        assertThrows(RegleMetierException.class, () -> InscriptionService.destination(Canal.SMS, null, MAIL));
    }
}
