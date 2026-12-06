package com.gilo.utilisateurs.service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gilo.commun.erreur.AuthentificationRefuseeException;
import com.gilo.commun.erreur.RegleMetierException;
import com.gilo.commun.erreur.RessourceIntrouvableException;
import com.gilo.commun.journal.Journal;
import com.gilo.utilisateurs.entite.CodeSecours;
import com.gilo.utilisateurs.entite.Utilisateur;
import com.gilo.utilisateurs.repository.CodeSecoursRepository;
import com.gilo.utilisateurs.repository.UtilisateurRepository;

/**
 * Authentification à deux facteurs (TOTP). Activation en deux temps : le secret est proposé, puis
 * confirmé par un premier code ; dix codes de secours à usage unique sont alors remis.
 */
@Service
public class MfaService {

    public record Configuration(String secret, String uriOtpauth) {
    }

    private static final int CODES_SECOURS = 10;

    private final UtilisateurRepository utilisateurs;
    private final CodeSecoursRepository secours;
    private final ChiffrementSecrets chiffrement;
    private final Journal journal;
    private final Clock horloge;

    MfaService(UtilisateurRepository utilisateurs, CodeSecoursRepository secours, ChiffrementSecrets chiffrement,
               Journal journal, Clock horloge) {
        this.utilisateurs = utilisateurs;
        this.secours = secours;
        this.chiffrement = chiffrement;
        this.journal = journal;
        this.horloge = horloge;
    }

    @Transactional
    public Configuration preparer(UUID utilisateurId) {
        Utilisateur u = charger(utilisateurId);
        if (u.isMfaActive()) {
            throw new RegleMetierException("Le MFA est déjà activé");
        }
        String secret = Totp.nouveauSecret();
        u.preparerMfa(chiffrement.chiffrer(secret));
        String compte = u.getTelephone() != null ? u.getTelephone() : u.getEmail();
        return new Configuration(secret, Totp.uri(secret, compte));
    }

    @Transactional
    public List<String> confirmer(UUID utilisateurId, String code) {
        Utilisateur u = charger(utilisateurId);
        if (u.getMfaSecretChiffre() == null || u.isMfaActive()) {
            throw new RegleMetierException("Commencez par demander l'activation du MFA");
        }
        if (!Totp.verifier(chiffrement.dechiffrer(u.getMfaSecretChiffre()), code, Instant.now(horloge))) {
            throw new AuthentificationRefuseeException("Code incorrect : vérifiez l'heure de votre téléphone");
        }
        u.activerMfa();
        secours.supprimerPourUtilisateur(u.getId());
        List<String> codes = new ArrayList<>();
        for (int i = 0; i < CODES_SECOURS; i++) {
            String c = Empreintes.aleatoire().substring(0, 10).toUpperCase().replace('-', 'X').replace('_', 'Y');
            codes.add(c);
            secours.save(new CodeSecours(u.getId(), Empreintes.sha256(c)));
        }
        journal.tracer(u.getId(), "ACTIVATION_MFA", "utilisateur:" + u.getId(), null);
        return codes;
    }

    @Transactional
    public void desactiver(UUID utilisateurId, String code) {
        Utilisateur u = charger(utilisateurId);
        if (!u.isMfaActive()) {
            return;
        }
        if (u.getRoles().contains(com.gilo.commun.securite.Roles.ADMINISTRATEUR)) {
            throw new RegleMetierException("Le MFA est obligatoire pour les administrateurs");
        }
        if (!codeValide(u, code)) {
            throw new AuthentificationRefuseeException("Code incorrect");
        }
        u.desactiverMfa();
        secours.supprimerPourUtilisateur(u.getId());
        journal.tracer(u.getId(), "DESACTIVATION_MFA", "utilisateur:" + u.getId(), null);
    }

    /** Code TOTP valide, ou code de secours non encore utilisé (qui est alors consommé). */
    boolean codeValide(Utilisateur u, String code) {
        if (code == null || u.getMfaSecretChiffre() == null) {
            return false;
        }
        String c = code.trim().replace(" ", "");
        if (Totp.verifier(chiffrement.dechiffrer(u.getMfaSecretChiffre()), c, Instant.now(horloge))) {
            return true;
        }
        String empreinte = Empreintes.sha256(c.toUpperCase());
        return secours.findByUtilisateurIdAndUtiliseLeIsNull(u.getId()).stream()
                .filter(s -> s.getEmpreinte().equals(empreinte)).findFirst()
                .map(s -> {
                    s.utiliser(Instant.now(horloge));
                    return true;
                }).orElse(false);
    }

    private Utilisateur charger(UUID id) {
        return utilisateurs.findById(id).orElseThrow(() -> new RessourceIntrouvableException("Compte introuvable"));
    }
}
