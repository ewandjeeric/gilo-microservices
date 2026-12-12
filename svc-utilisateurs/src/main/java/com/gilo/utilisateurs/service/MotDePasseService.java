package com.gilo.utilisateurs.service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gilo.commun.Contacts;
import com.gilo.commun.erreur.AuthentificationRefuseeException;
import com.gilo.commun.erreur.RessourceIntrouvableException;
import com.gilo.commun.journal.Journal;
import com.gilo.utilisateurs.entite.CodeVerification;
import com.gilo.utilisateurs.entite.Utilisateur;
import com.gilo.utilisateurs.repository.UtilisateurRepository;

/** Mot de passe oublié (code par SMS ou e-mail) et changement de mot de passe. */
@Service
public class MotDePasseService {

    private final UtilisateurRepository utilisateurs;
    private final ConnexionService connexion;
    private final CodesService codes;
    private final JetonsService jetons;
    private final PasswordEncoder encodeur;
    private final Journal journal;
    private final Clock horloge;

    MotDePasseService(UtilisateurRepository utilisateurs, ConnexionService connexion, CodesService codes,
                      JetonsService jetons, PasswordEncoder encodeur, Journal journal, Clock horloge) {
        this.utilisateurs = utilisateurs;
        this.connexion = connexion;
        this.codes = codes;
        this.jetons = jetons;
        this.encodeur = encodeur;
        this.journal = journal;
        this.horloge = horloge;
    }

    /**
     * Retourne toujours un identifiant de demande, que le compte existe ou non : la réponse ne
     * permet pas de savoir si un numéro est inscrit sur GILO.
     */
    @Transactional
    public UUID demander(String identifiant) {
        return connexion.rechercher(identifiant)
                .filter(u -> u.getStatut() == Utilisateur.Statut.ACTIF)
                // Envoi au contact enregistré du compte (son indicatif), pas au numéro tel que saisi.
                .map(u -> codes.envoyer(CodeVerification.Type.MOT_DE_PASSE_OUBLIE, u.getId(),
                        Contacts.estEmail(identifiant) ? u.getEmail() : u.getTelephone(), u.getLangue()).getId())
                .orElseGet(() -> codes.leurre(identifiant == null ? "" : identifiant).getId());
    }

    /** Nouveau mot de passe ; toutes les sessions ouvertes sont fermées. */
    @Transactional(noRollbackFor = AuthentificationRefuseeException.class)
    public void reinitialiser(UUID demandeId, String code, String nouveau) {
        CodeVerification c = codes.verifier(demandeId, CodeVerification.Type.MOT_DE_PASSE_OUBLIE, code);
        Utilisateur u = utilisateurs.findById(c.getUtilisateurId())
                .orElseThrow(() -> new RessourceIntrouvableException("Compte introuvable"));
        PolitiqueMotDePasse.verifier(nouveau, u.getTelephone(), u.getEmail());
        u.changerMotDePasse(encodeur.encode(nouveau), Instant.now(horloge));
        jetons.revoquerTout(u.getId());
        journal.tracer(u.getId(), "REINITIALISATION_MOT_DE_PASSE", "utilisateur:" + u.getId(), null);
    }

    @Transactional
    public void changer(UUID utilisateurId, String actuel, String nouveau) {
        Utilisateur u = utilisateurs.findById(utilisateurId)
                .orElseThrow(() -> new RessourceIntrouvableException("Compte introuvable"));
        if (actuel == null || !encodeur.matches(actuel, u.getMotDePasseHache())) {
            throw new AuthentificationRefuseeException("Mot de passe actuel incorrect");
        }
        PolitiqueMotDePasse.verifier(nouveau, u.getTelephone(), u.getEmail());
        u.changerMotDePasse(encodeur.encode(nouveau), Instant.now(horloge));
        jetons.revoquerTout(u.getId());
        journal.tracer(u.getId(), "CHANGEMENT_MOT_DE_PASSE", "utilisateur:" + u.getId(), null);
    }
}
