package com.gilo.utilisateurs.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import org.junit.jupiter.api.Test;

/** Vecteurs de test de la RFC 6238 (secret ASCII « 12345678901234567890 », HMAC-SHA1). */
class TotpTest {

    private static final String SECRET = Totp.base32("12345678901234567890".getBytes(StandardCharsets.US_ASCII));

    @Test
    void base32DeLaRfc() {
        assertEquals("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", SECRET);
    }

    @Test
    void vecteursRfc6238() {
        assertEquals("287082", Totp.codeA(SECRET, Instant.ofEpochSecond(59)));
        assertEquals("081804", Totp.codeA(SECRET, Instant.ofEpochSecond(1111111109)));
        assertEquals("050471", Totp.codeA(SECRET, Instant.ofEpochSecond(1111111111)));
        assertEquals("005924", Totp.codeA(SECRET, Instant.ofEpochSecond(1234567890)));
        assertEquals("279037", Totp.codeA(SECRET, Instant.ofEpochSecond(2000000000)));
    }

    @Test
    void decalageDUnPasTolere() {
        Instant t = Instant.ofEpochSecond(1_800_000_000L);
        String code = Totp.codeA(SECRET, t);
        assertTrue(Totp.verifier(SECRET, code, t.plusSeconds(30)));
        assertTrue(Totp.verifier(SECRET, code, t.minusSeconds(30)));
        assertFalse(Totp.verifier(SECRET, code, t.plusSeconds(90)));
        assertFalse(Totp.verifier(SECRET, "12345", t));
    }

    @Test
    void allerRetourBase32() {
        String s = Totp.nouveauSecret();
        assertEquals(32, s.length());
        assertEquals(s, Totp.base32(Totp.deBase32(s)));
    }
}
