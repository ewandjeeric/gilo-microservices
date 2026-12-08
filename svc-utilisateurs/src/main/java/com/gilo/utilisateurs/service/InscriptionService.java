package com.gilo.utilisateurs.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gilo.commun.Contacts;
import com.gilo.commun.Pays;
import com.gilo.commun.erreur.AuthentificationRefuseeException;
import com.gilo.commun.erreur.ConflitException;
import com.gilo.commun.erreur.RegleMetierException;
import com.gilo.commun.erreur.RessourceIntrouvableException;
import com.gilo.commun.evenements.PublicateurEvenements;
import com.gilo.commun.evenements.contrats.UtilisateurInscrit;
import com.gilo.commun.journal.Journal;
import com.gilo.commun.securite.Roles;
import com.gilo.utilisateurs.entite.CodeVerification;
import com.gilo.utilisateurs.entite.Utilisateur;
import com.gilo.utilisateurs.repository.CodeVerificationRepository;
import com.gilo.utilisateurs.repository.UtilisateurRepository;

/**
 * Création de compte (UC-01) : le compte est créé en attente avec le mot de passe haché, un code
 * est envoyé au contact, puis le compte devient actif avec les profils bailleur et locataire.
 */
@Service
public class InscriptionService {

    /** Canal d'envoi du code de vérification. */
    public enum Canal { SMS, EMAIL }

    /** {@code pays} : code ISO 3166-1 alpha-2 (ex. CM) qui donne l'indicatif du téléphone ; vide = CM. */
    public record Demande(String telephone, String email, String motDePasse, String prenom, String nom,
                          String langue, boolean consentement, Canal canal, String pays) {
    }

    private final UtilisateurRepository utilisateurs;
    private final CodeVerificationRepository codesRepo;
    private final CodesService codes;
    private final JetonsService jetons;
    private final PasswordEncoder encodeur;
    private final PublicateurEvenements evenements;
    private final Journal journal;
    private final Clock horloge;

    InscriptionService(UtilisateurRepository utilisateurs, CodeVerificationRepository codesRepo, CodesService codes,
                       JetonsService jetons, PasswordEncoder encodeur, PublicateurEvenements evenements,
                       Journal journal, Clock horloge) {
        this.utilisateurs = utilisateurs;
        this.codesRepo = codesRepo;
        this.codes = codes;
        this.jetons = jetons;
        this.encodeur = encodeur;
        this.evenements = evenements;
        this.journal = journal;
        this.horloge = horloge;
    }

    /** Retourne l'identifiant de la demande de code, à renvoyer avec le code reçu. */
    @Transactional
    public UUID inscrire(Demande d) {
        if (!d.consentement()) {
            throw new RegleMetierException("L'acceptation des conditions d'utilisation est obligatoire");
        }
        String pays;
        String telephone;
        String email;
        try {
            pays = Pays.normaliser(d.pays());
            telephone = vide(d.telephone()) ? null : Contacts.normaliserTelephone(d.telephone(), pays);
            email = vide(d.email()) ? null : Contacts.normaliserEmail(d.email());
        } catch (IllegalArgumentException e) {
            throw new RegleMetierException(e.getMessage());
        }
        if (telephone == null && email == null) {
            throw new RegleMetierException("Indiquez un numéro de téléphone ou une adresse e-mail");
        }
        PolitiqueMotDePasse.verifier(d.motDePasse(), telephone, email);
        liberer(telephone == null ? Optional.empty() : utilisateurs.findByTelephone(telephone));
        liberer(email == null ? Optional.empty() : utilisateurs.findByEmail(email));

        Instant maintenant = Instant.now(horloge);
        Utilisateur u = utilisateurs.save(new Utilisateur(d.prenom(), d.nom(), telephone, email,
                encodeur.encode(d.motDePasse()), d.langue(), pays, maintenant, maintenant));
        return codes.envoyer(CodeVerification.Type.INSCRIPTION, u.getId(), destination(d.canal(), telephone, email),
                u.getLangue()).getId();
    }

    /**
     * Contact qui reçoit le code : celui du canal demandé, sinon le téléphone s'il est renseigné,
     * sinon l'e-mail.
     */
    static String destination(Canal canal, String telephone, String email) {
        if (canal == Canal.EMAIL) {
            if (email == null) {
                throw new RegleMetierException("Indiquez une adresse e-mail pour recevoir le code par e-mail");
            }
            return email;
        }
        if (canal == Canal.SMS) {
            if (telephone == null) {
                throw new RegleMetierException("Indiquez un numéro de téléphone pour recevoir le code par SMS");
            }
            return telephone;
        }
        return telephone != null ? telephone : email;
    }

    @Transactional
    public UUID renvoyerCode(UUID inscriptionId) {
        return renvoyerCode(inscriptionId, null);
    }

    /** Nouveau code, éventuellement par un autre canal (ex. e-mail si le SMS n'arrive pas). */
    @Transactional
    public UUID renvoyerCode(UUID inscriptionId, Canal canal) {
        CodeVerification precedent = codesRepo.findById(inscriptionId)
                .filter(c -> c.getType() == CodeVerification.Type.INSCRIPTION && c.getUtilisateurId() != null)
                .orElseThrow(() -> new RessourceIntrouvableException("Inscription introuvable"));
        Utilisateur u = utilisateurs.findById(precedent.getUtilisateurId())
                .filter(x -> x.getStatut() == Utilisateur.Statut.EN_ATTENTE)
                .orElseThrow(() -> new RessourceIntrouvableException("Inscription introuvable ou déjà vérifiée"));
        String contact = canal == null ? precedent.getContact() : destination(canal, u.getTelephone(), u.getEmail());
        return codes.envoyer(CodeVerification.Type.INSCRIPTION, u.getId(), contact, u.getLangue()).getId();
    }

    /** Vérifie le code, active le compte et ouvre directement une session. */
    @Transactional(noRollbackFor = AuthentificationRefuseeException.class)
    public JetonsService.Jetons verifier(UUID inscriptionId, String code, String appareil) {
        CodeVerification c = codes.verifier(inscriptionId, CodeVerification.Type.INSCRIPTION, code);
        Utilisateur u = utilisateurs.findById(c.getUtilisateurId())
                .filter(x -> x.getStatut() == Utilisateur.Statut.EN_ATTENTE)
                .orElseThrow(() -> new ConflitException("Ce compte est déjà activé"));
        u.activer(Set.of(Roles.BAILLEUR, Roles.LOCATAIRE));
        u.connexionReussie(Instant.now(horloge));
        evenements.publier(new UtilisateurInscrit(u.getId(), u.getPrenom(), u.getNom(), u.getTelephone(),
                u.getEmail(), u.getLangue()));
        journal.tracer(u.getId(), "INSCRIPTION", "utilisateur:" + u.getId(), null);
        return jetons.ouvrirSession(u, appareil, false);
    }

    /** Un contact pris par un compte actif est refusé ; une ancienne inscription non vérifiée est effacée. */
    private void liberer(Optional<Utilisateur> existant) {
        existant.ifPresent(u -> {
            if (u.getStatut() != Utilisateur.Statut.EN_ATTENTE) {
                throw new ConflitException("Un compte existe déjà avec ce contact : connectez-vous");
            }
            codesRepo.supprimerPourUtilisateur(u.getId());
            utilisateurs.delete(u);
            utilisateurs.flush();
        });
    }

    private static boolean vide(String s) {
        return s == null || s.isBlank();
    }
}
