package com.gilo.commun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ContactsTest {

    @Test
    void telephonesCamerounais() {
        assertEquals("+237690112233", Contacts.normaliserTelephone("690 11 22 33"));
        assertEquals("+237233445566", Contacts.normaliserTelephone("233-44-55-66"));
        assertEquals("+237690112233", Contacts.normaliserTelephone("00237690112233"));
        assertEquals("+237690112233", Contacts.normaliserTelephone("237690112233"));
        assertEquals("+33612345678", Contacts.normaliserTelephone("+33 6 12 34 56 78"));
    }

    @Test
    void emails() {
        assertEquals("eric@exemple.cm", Contacts.normaliser("  Eric@Exemple.CM "));
    }

    @Test
    void contactsInvalides() {
        assertThrows(IllegalArgumentException.class, () -> Contacts.normaliserTelephone("12"));
        assertThrows(IllegalArgumentException.class, () -> Contacts.normaliser("pas-un-mail@"));
    }
}
