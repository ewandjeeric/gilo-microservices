package com.gilo.utilisateurs.service;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Chiffrement AES-256-GCM des secrets TOTP stockés en base. */
@Component
public class ChiffrementSecrets {

    private static final Logger LOG = LoggerFactory.getLogger(ChiffrementSecrets.class);
    private static final SecureRandom ALEATOIRE = new SecureRandom();

    private final SecretKey cle;

    ChiffrementSecrets(ProprietesSecurite proprietes) {
        String k = proprietes.cleChiffrementMfa();
        byte[] octets;
        if (k == null || k.isBlank()) {
            LOG.warn("gilo.auth.cle-chiffrement-mfa absente : clé temporaire (les MFA configurés seront perdus au redémarrage)");
            octets = new byte[32];
            ALEATOIRE.nextBytes(octets);
        } else {
            octets = Base64.getDecoder().decode(k);
            if (octets.length != 32) {
                throw new IllegalStateException("gilo.auth.cle-chiffrement-mfa doit faire 32 octets (Base64)");
            }
        }
        this.cle = new SecretKeySpec(octets, "AES");
    }

    public String chiffrer(String clair) {
        try {
            byte[] iv = new byte[12];
            ALEATOIRE.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, cle, new GCMParameterSpec(128, iv));
            byte[] chiffre = c.doFinal(clair.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length + chiffre.length).put(iv).put(chiffre).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public String dechiffrer(String texte) {
        try {
            byte[] tout = Base64.getDecoder().decode(texte);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, cle, new GCMParameterSpec(128, tout, 0, 12));
            return new String(c.doFinal(tout, 12, tout.length - 12), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Secret MFA illisible", e);
        }
    }
}
