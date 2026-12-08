package com.gilo.commun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PaysTest {

    @Test
    void indicatifDuPays() {
        assertEquals("+237", Pays.indicatif("CM"));
        assertEquals("+33", Pays.indicatif("fr"));
        assertEquals("+237", Pays.indicatif(null));
        assertThrows(IllegalArgumentException.class, () -> Pays.indicatif("XX"));
    }

    @Test
    void numeroNationalPrefixeParLIndicatifDuPays() {
        assertEquals("+237690112233", Contacts.normaliserTelephone("690 11 22 33", "CM"));
        assertEquals("+33612345678", Contacts.normaliserTelephone("06 12 34 56 78", "FR"));
        assertEquals("+2250701020304", Contacts.normaliserTelephone("07 01 02 03 04", "CI"));
        assertEquals("+242061234567", Contacts.normaliserTelephone("06 123 45 67", "CG"));
        assertEquals("+24174123456", Contacts.normaliserTelephone("074 12 34 56", "GA"));
        assertEquals("+390612345678", Contacts.normaliserTelephone("06 1234 5678", "IT"));
    }

    @Test
    void numeroInternationalCoherentAvecLePays() {
        assertEquals("+237690112233", Contacts.normaliserTelephone("+237 690 11 22 33", "CM"));
        assertEquals("+33612345678", Contacts.normaliserTelephone("0033 6 12 34 56 78", "FR"));
        assertThrows(IllegalArgumentException.class, () -> Contacts.normaliserTelephone("+33612345678", "CM"));
    }

    @Test
    void listeTrieeEtTraduite() {
        var fr = Pays.liste("fr");
        assertTrue(fr.stream().anyMatch(p -> p.code().equals("CM") && p.nom().equals("Cameroun")
                && p.indicatif().equals("+237")));
        assertTrue(Pays.liste("en").stream().anyMatch(p -> p.nom().equals("Cameroon")));
        assertEquals("Afrique du Sud", fr.get(0).nom());
    }
}
