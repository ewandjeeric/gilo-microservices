package com.gilo.utilisateurs.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gilo.commun.Contacts;
import com.gilo.commun.erreur.AccesRefuseException;
import com.gilo.commun.erreur.AuthentificationRefuseeException;
import com.gilo.commun.erreur.TropDeDemandesException;
import com.gilo.commun.journal.Journal;
import com.gilo.utilisateurs.entite.DefiMfa;
import com.gilo.utilisateurs.entite.Utilisateur;
import com.gilo.utilisateurs.repository.DefiMfaRepository;
import com.gilo.utilisateurs.repository.UtilisateurRepository;

/**
 * Connexion par identifiant (téléphone ou e-mail) et mot de passe, avec blocage après cinq
 * échecs (jusqu'à la réinitialisation du mot de passe) et, si l'utilisateur l'a activé, second facteur TOTP.
 */
@Service
public class ConnexionService {

    /** Résultat : soit des jetons, soit un défi MFA à résoudre. */
    public record Resultat(JetonsService.Jetons jetons, UUID defiMfa) {
    }

    private static final String MESSAGE = "Identifiant ou mot de passe incorrect";
    /** Compte bloqué : à la cinquième erreur puis à chaque essai, jusqu'au nouveau mot de passe. */
    static final String BLOQUE = "Compte bloqué après 5 tentatives échouées. "
            + "Utilisez « Mot de passe oublié » pour le débloquer.";
    private static final Duration DUREE_DEFI = Duration.ofMinutes(5);

    private final UtilisateurRepository utilisateurs;
    private final DefiMfaRepository defis;
    private final PasswordEncoder encodeur;
    private final JetonsService jetons;
    private final MfaService mfa;
    private final Journal journal;
    private final Clock horloge;
    /** Empreinte factice : même temps de calcul qu'un compte existant, pour ne pas révéler les identifiants. */
    private final String empreinteFactice;

    ConnexionService(UtilisateurRepository utilisateurs, DefiMfaRepository defis, PasswordEncoder encodeur,
                     JetonsService jetons, MfaService mfa, Journal journal, Clock horloge) {
        this.utilisateurs = utilisateurs;
        this.defis = defis;
        this.encodeur = encodeur;
        this.jetons = jetons;
        this.mfa = mfa;
        this.journal = journal;
        this.horloge = horloge;
        this.empreinteFactice = encodeur.encode("gilo-" + UUID.randomUUID());
    }

    @Transactional(noRollbackFor = {AuthentificationRefuseeException.class, TropDeDemandesException.class})
    public Resultat connecter(String identifiant, String motDePasse, String appareil) {
        Instant maintenant = Instant.now(horloge);
        Optional<Utilisateur> trouve = rechercher(identifiant);
        if (trouve.isEmpty()) {
            encodeur.matches(motDePasse == null ? "" : motDePasse, empreinteFactice);
            throw new AuthentificationRefuseeException(MESSAGE);
        }
        Utilisateur u = trouve.get();
        if (u.estVerrouille(maintenant)) {
            throw new TropDeDemandesException(BLOQUE);
        }
        if (motDePasse == null || !encodeur.matches(motDePasse, u.getMotDePasseHache())) {
            if (u.echecConnexion(maintenant)) {
                journal.tracer(u.getId(), "VERROUILLAGE_COMPTE", "utilisateur:" + u.getId(), null);
                throw new TropDeDemandesException(BLOQUE);
            }
            throw new AuthentificationRefuseeException(MESSAGE);
        }
        if (u.getStatut() == Utilisateur.Statut.EN_ATTENTE) {
            throw new AccesRefuseException("Vérifiez d'abord votre contact avec le code reçu");
        }
        if (u.getStatut() == Utilisateur.Statut.SUSPENDU) {
            throw new AccesRefuseException("Ce compte est suspendu. Contactez le support GILO.");
        }
        if (encodeur.upgradeEncoding(u.getMotDePasseHache())) {
            u.changerMotDePasse(encodeur.encode(motDePasse), u.getMotDePasseModifieLe());
        }
        if (u.isMfaActive()) {
            DefiMfa defi = defis.save(new DefiMfa(u.getId(), appareil, maintenant.plus(DUREE_DEFI)));
            return new Resultat(null, defi.getId());
        }
        u.connexionReussie(maintenant);
        return new Resultat(jetons.ouvrirSession(u, appareil, false), null);
    }

    /** Second facteur : code de l'application d'authentification ou code de secours. */
    @Transactional(noRollbackFor = AuthentificationRefuseeException.class)
    public JetonsService.Jetons validerMfa(UUID defiId, String code) {
        Instant maintenant = Instant.now(horloge);
        DefiMfa defi = defis.findById(defiId).filter(d -> d.utilisable(maintenant))
                .orElseThrow(() -> new AuthentificationRefuseeException("Connexion expirée, recommencez"));
        Utilisateur u = utilisateurs.findById(defi.getUtilisateurId())
                .orElseThrow(() -> new AuthentificationRefuseeException("Connexion expirée, recommencez"));
        if (!mfa.codeValide(u, code)) {
            defi.echec();
            throw new AuthentificationRefuseeException("Code incorrect");
        }
        defis.delete(defi);
        u.connexionReussie(maintenant);
        return jetons.ouvrirSession(u, defi.getAppareil(), true);
    }

    /**
     * Compte désigné par un téléphone ou un e-mail (connexion, mot de passe oublié). Un numéro saisi sans
     * indicatif est d'abord lu comme camerounais ; à défaut, on retient le seul compte dont le numéro se
     * termine par ces chiffres : l'inscription enregistre l'indicatif du pays choisi (ex. +20 pour l'Égypte),
     * que la connexion ne demande pas. Plusieurs comptes possibles : aucun, il faut alors saisir l'indicatif.
     */
    Optional<Utilisateur> rechercher(String identifiant) {
        if (identifiant == null || identifiant.isBlank()) {
            return Optional.empty();
        }
        Optional<Utilisateur> trouve;
        try {
            String c = Contacts.normaliser(identifiant);
            trouve = Contacts.estEmail(c) ? utilisateurs.findByEmail(c) : utilisateurs.findByTelephone(c);
        } catch (IllegalArgumentException e) {
            trouve = Optional.empty();
        }
        return trouve.isPresent() ? trouve : parNumeroNational(identifiant);
    }

    private Optional<Utilisateur> parNumeroNational(String identifiant) {
        String brut = identifiant.replaceAll("[\\s.()-]", "");
        if (Contacts.estEmail(brut) || brut.startsWith("+") || brut.startsWith("00") || !brut.matches("\\d{7,12}")) {
            return Optional.empty();
        }
        // Le 0 initial (ex. 06 12 34 56 78 en France) disparaît du format international.
        List<Utilisateur> candidats = utilisateurs.findByTelephoneEndingWith(brut.replaceFirst("^0+", ""));
        return candidats.size() == 1 ? Optional.of(candidats.get(0)) : Optional.empty();
    }
}
