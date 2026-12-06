package com.gilo.utilisateurs.service;

import java.nio.ByteBuffer;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Codes à usage unique basés sur le temps (TOTP, RFC 6238) : HMAC-SHA1, 6 chiffres, pas de 30
 * secondes, compatible avec Google Authenticator, Microsoft Authenticator, Aegis, etc.
 * Un décalage d'un pas avant ou après est toléré (horloge du téléphone).
 */
public final class Totp {

    private static final int PAS_SECONDES = 30;
    private static final int CHIFFRES = 6;
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    private Totp() {
    }

    /** Secret de 160 bits, encodé en Base32 pour la saisie manuelle ou le QR code. */
    public static String nouveauSecret() {
        byte[] b = new byte[20];
        new SecureRandom().nextBytes(b);
        return base32(b);
    }

    public static boolean verifier(String secretBase32, String code, Instant maintenant) {
        if (code == null || !code.matches("\\d{6}")) {
            return false;
        }
        long pas = maintenant.getEpochSecond() / PAS_SECONDES;
        byte[] cle = deBase32(secretBase32);
        for (long d = -1; d <= 1; d++) {
            if (code(cle, pas + d).equals(code)) {
                return true;
            }
        }
        return false;
    }

    /** Code attendu à un instant (utile aux tests). */
    public static String codeA(String secretBase32, Instant instant) {
        return code(deBase32(secretBase32), instant.getEpochSecond() / PAS_SECONDES);
    }

    /** Adresse otpauth:// à afficher en QR code dans l'application. */
    public static String uri(String secretBase32, String compte) {
        String c = compte.replace(" ", "%20").replace("+", "%2B").replace("@", "%40");
        return "otpauth://totp/GILO:" + c + "?secret=" + secretBase32 + "&issuer=GILO&digits=6&period=30";
    }

    static String code(byte[] cle, long compteur) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(cle, "HmacSHA1"));
            byte[] h = mac.doFinal(ByteBuffer.allocate(8).putLong(compteur).array());
            int o = h[h.length - 1] & 0x0f;
            int binaire = ((h[o] & 0x7f) << 24) | ((h[o + 1] & 0xff) << 16) | ((h[o + 2] & 0xff) << 8) | (h[o + 3] & 0xff);
            return String.format("%0" + CHIFFRES + "d", binaire % (int) Math.pow(10, CHIFFRES));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException(e);
        }
    }

    static String base32(byte[] donnees) {
        StringBuilder sb = new StringBuilder();
        int tampon = 0;
        int bits = 0;
        for (byte b : donnees) {
            tampon = (tampon << 8) | (b & 0xff);
            bits += 8;
            while (bits >= 5) {
                sb.append(ALPHABET.charAt((tampon >> (bits - 5)) & 31));
                bits -= 5;
            }
        }
        if (bits > 0) {
            sb.append(ALPHABET.charAt((tampon << (5 - bits)) & 31));
        }
        return sb.toString();
    }

    static byte[] deBase32(String texte) {
        String t = texte.replace("=", "").replace(" ", "").toUpperCase();
        ByteBuffer sortie = ByteBuffer.allocate(t.length() * 5 / 8);
        int tampon = 0;
        int bits = 0;
        for (char c : t.toCharArray()) {
            int v = ALPHABET.indexOf(c);
            if (v < 0) {
                throw new IllegalArgumentException("Secret Base32 invalide");
            }
            tampon = (tampon << 5) | v;
            bits += 5;
            if (bits >= 8) {
                sortie.put((byte) ((tampon >> (bits - 8)) & 0xff));
                bits -= 8;
            }
        }
        return sortie.array();
    }
}
