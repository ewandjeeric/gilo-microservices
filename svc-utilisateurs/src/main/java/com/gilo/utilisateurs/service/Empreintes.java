package com.gilo.utilisateurs.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

/** Codes à 6 chiffres, valeurs aléatoires et empreintes (HMAC-SHA256, SHA-256). */
@Component
public class Empreintes {

    private static final SecureRandom ALEATOIRE = new SecureRandom();

    private final byte[] secret;

    Empreintes(ProprietesSecurite proprietes) {
        if (proprietes.secretCodes() == null || proprietes.secretCodes().length() < 16) {
            throw new IllegalStateException("gilo.auth.secret-codes doit contenir au moins 16 caractères");
        }
        this.secret = proprietes.secretCodes().getBytes(StandardCharsets.UTF_8);
    }

    public String nouveauCode() {
        return String.format("%06d", ALEATOIRE.nextInt(1_000_000));
    }

    /** Valeur aléatoire de 256 bits, encodée en Base64 URL (jetons de renouvellement, invitations). */
    public static String aleatoire() {
        byte[] b = new byte[32];
        ALEATOIRE.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    /** Empreinte d'un code court : HMAC avec le secret serveur, pour qu'une fuite de la base ne suffise pas. */
    public String hmac(String valeur) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(valeur.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean hmacCorrespond(String valeur, String empreinte) {
        return valeur != null && empreinte != null && MessageDigest.isEqual(
                hmac(valeur).getBytes(StandardCharsets.UTF_8), empreinte.getBytes(StandardCharsets.UTF_8));
    }

    /** Empreinte d'une valeur longue et aléatoire (jeton de renouvellement) : SHA-256 suffit. */
    public static String sha256(String valeur) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(valeur.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
