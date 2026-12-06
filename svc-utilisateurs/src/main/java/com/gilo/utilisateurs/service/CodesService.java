package com.gilo.utilisateurs.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gilo.commun.Contacts;
import com.gilo.commun.erreur.AuthentificationRefuseeException;
import com.gilo.commun.erreur.TropDeDemandesException;
import com.gilo.commun.evenements.PublicateurEvenements;
import com.gilo.commun.evenements.contrats.CodeVerificationDemande;
import com.gilo.utilisateurs.entite.CodeVerification;
import com.gilo.utilisateurs.repository.CodeVerificationRepository;

/** Envoi et contrôle des codes à 6 chiffres (inscription, changement de contact, mot de passe oublié). */
@Service
public class CodesService {

    private static final Logger LOG = LoggerFactory.getLogger(CodesService.class);

    private final CodeVerificationRepository codes;
    private final Empreintes empreintes;
    private final PublicateurEvenements evenements;
    private final ProprietesSecurite proprietes;
    private final Clock horloge;

    CodesService(CodeVerificationRepository codes, Empreintes empreintes, PublicateurEvenements evenements,
                 ProprietesSecurite proprietes, Clock horloge) {
        this.codes = codes;
        this.empreintes = empreintes;
        this.evenements = evenements;
        this.proprietes = proprietes;
        this.horloge = horloge;
        if (proprietes.journaliserCodes()) {
            LOG.warn("Les codes de vérification sont écrits dans les journaux (gilo.auth.journaliser-codes=true) : "
                    + "à désactiver en production avec GILO_AUTH_JOURNALISER_CODES=false");
        }
    }

    /** Crée un code et publie sa demande d'envoi. Limité à N envois par contact et par heure. */
    @Transactional
    public CodeVerification envoyer(CodeVerification.Type type, UUID utilisateurId, String contact, String langue) {
        Instant maintenant = Instant.now(horloge);
        if (codes.countByContactAndCreeLeAfter(contact, maintenant.minus(Duration.ofHours(1))) >= proprietes.codesParHeure()) {
            throw new TropDeDemandesException("Trop de codes demandés pour ce contact, réessayez dans une heure");
        }
        String code = empreintes.nouveauCode();
        CodeVerification c = codes.save(new CodeVerification(type, utilisateurId, contact, empreintes.hmac(code),
                maintenant.plus(proprietes.dureeCode()), maintenant));
        evenements.publier(new CodeVerificationDemande(contact, Contacts.estEmail(contact), code,
                langue == null ? "fr" : langue, type.name()));
        if (proprietes.journaliserCodes()) {
            // Visible dès la création, sans dépendre de RabbitMQ ni du service Notifications
            LOG.info("Code {} pour {} (demande {}) : {}", type, contact, c.getId(), code);
        }
        return c;
    }

    /**
     * Demande « mot de passe oublié » sur un identifiant inconnu : un enregistrement sans
     * utilisateur ni envoi, pour que la réponse soit identique à celle d'un compte existant.
     */
    @Transactional
    public CodeVerification leurre(String contact) {
        Instant maintenant = Instant.now(horloge);
        return codes.save(new CodeVerification(CodeVerification.Type.MOT_DE_PASSE_OUBLIE, null, contact,
                empreintes.hmac(Empreintes.aleatoire()), maintenant.plus(proprietes.dureeCode()), maintenant));
    }

    /** Vérifie un code ; une erreur compte comme une tentative (5 au maximum). */
    @Transactional(noRollbackFor = AuthentificationRefuseeException.class)
    public CodeVerification verifier(UUID demandeId, CodeVerification.Type type, String code) {
        Instant maintenant = Instant.now(horloge);
        CodeVerification c = codes.findById(demandeId).filter(x -> x.getType() == type)
                .orElseThrow(() -> new AuthentificationRefuseeException("Code invalide ou expiré"));
        if (!c.utilisable(maintenant)) {
            throw new AuthentificationRefuseeException("Code invalide ou expiré : demandez un nouveau code");
        }
        if (c.getUtilisateurId() == null || !empreintes.hmacCorrespond(code, c.getCodeHache())) {
            c.echec();
            throw new AuthentificationRefuseeException("Code incorrect");
        }
        c.utiliser(maintenant);
        return c;
    }
}
