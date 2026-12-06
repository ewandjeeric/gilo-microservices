package com.gilo.utilisateurs.service;

import java.text.ParseException;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;

/**
 * Clé de signature des jetons d'accès (ECDSA P-256, algorithme ES256). En production, la clé est
 * fournie par gilo.auth.cle-signature ; sans clé, une clé temporaire est générée au démarrage
 * (développement uniquement : les jetons deviennent invalides au redémarrage).
 * Pour la rotation, une nouvelle clé reçoit un nouvel identifiant (kid) ; la passerelle et les
 * services la découvrent par /.well-known/jwks.json.
 */
@Component
public class CleSignature {

    private static final Logger LOG = LoggerFactory.getLogger(CleSignature.class);

    private final ECKey cle;

    CleSignature(ProprietesSecurite proprietes) throws ParseException, JOSEException {
        String jwk = proprietes.cleSignature();
        if (jwk == null || jwk.isBlank()) {
            LOG.warn("Aucune clé de signature configurée (gilo.auth.cle-signature) : clé temporaire générée. "
                    + "Ne pas utiliser en production.");
            this.cle = generer();
        } else {
            ECKey lue = ECKey.parse(jwk);
            if (!lue.isPrivate()) {
                throw new IllegalStateException("gilo.auth.cle-signature doit contenir la partie privée (d)");
            }
            this.cle = lue;
        }
    }

    public ECKey privee() {
        return cle;
    }

    /** Clés publiques seulement, telles que publiées sur /.well-known/jwks.json. */
    public JWKSet publiques() {
        return new JWKSet(cle.toPublicJWK());
    }

    public static ECKey generer() throws JOSEException {
        return new ECKeyGenerator(Curve.P_256).keyUse(KeyUse.SIGNATURE).keyID(UUID.randomUUID().toString())
                .generate();
    }

    /** Génère une clé à placer dans GILO_AUTH_CLESIGNATURE : java -cp svc-utilisateurs.jar ... CleSignature */
    public static void main(String[] args) throws JOSEException {
        System.out.println(generer().toJSONString());
    }
}
