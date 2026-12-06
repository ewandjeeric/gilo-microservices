package com.gilo.utilisateurs.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gilo.commun.erreur.AuthentificationRefuseeException;
import com.gilo.commun.journal.Journal;
import com.gilo.utilisateurs.entite.JetonRenouvellement;
import com.gilo.utilisateurs.entite.Utilisateur;
import com.gilo.utilisateurs.repository.JetonRenouvellementRepository;
import com.gilo.utilisateurs.repository.UtilisateurRepository;

/**
 * Émission des jetons : jeton d'accès JWT signé (15 minutes) et jeton de renouvellement opaque
 * (session de 30 jours, prolongée à chaque usage), avec rotation et détection de réutilisation.
 */
@Service
public class JetonsService {

    private static final Logger LOG = LoggerFactory.getLogger(JetonsService.class);

    /** Réponse de connexion : jetons, durée du jeton d'accès en secondes et rôles. */
    public record Jetons(String jetonAcces, String jetonRenouvellement, long expireDans, List<String> roles,
                         UUID utilisateurId) {
    }

    private final JwtEncoder encodeur;
    private final CleSignature cle;
    private final JetonRenouvellementRepository sessions;
    private final UtilisateurRepository utilisateurs;
    private final ProprietesSecurite proprietes;
    private final Journal journal;
    private final Clock horloge;

    JetonsService(JwtEncoder encodeur, CleSignature cle, JetonRenouvellementRepository sessions,
                  UtilisateurRepository utilisateurs, ProprietesSecurite proprietes, Journal journal, Clock horloge) {
        this.encodeur = encodeur;
        this.cle = cle;
        this.sessions = sessions;
        this.utilisateurs = utilisateurs;
        this.proprietes = proprietes;
        this.journal = journal;
        this.horloge = horloge;
    }

    /** Ouvre une nouvelle session (nouvelle famille de jetons). */
    @Transactional
    public Jetons ouvrirSession(Utilisateur u, String appareil, boolean avecMfa) {
        return emettre(u, UUID.randomUUID(), appareil, avecMfa);
    }

    /** Échange un jeton de renouvellement contre un nouveau couple de jetons. */
    @Transactional(noRollbackFor = AuthentificationRefuseeException.class)
    public Jetons renouveler(String jetonRenouvellement) {
        Instant maintenant = Instant.now(horloge);
        JetonRenouvellement j = sessions.findByEmpreinte(Empreintes.sha256(jetonRenouvellement == null ? "" : jetonRenouvellement))
                .orElseThrow(() -> new AuthentificationRefuseeException("Session expirée, reconnectez-vous"));
        if (j.dejaRemplace()) {
            // Un jeton déjà échangé revient : il a été copié. On ferme toute la session.
            revoquerFamille(j.getFamille(), maintenant);
            journal.tracer(j.getUtilisateurId(), "REUTILISATION_JETON", "session:" + j.getFamille(), j.getAppareil());
            LOG.warn("Réutilisation d'un jeton de renouvellement : session {} révoquée", j.getFamille());
            throw new AuthentificationRefuseeException("Session expirée, reconnectez-vous");
        }
        if (!j.valide(maintenant)) {
            throw new AuthentificationRefuseeException("Session expirée, reconnectez-vous");
        }
        Utilisateur u = utilisateurs.findById(j.getUtilisateurId())
                .filter(x -> x.getStatut() == Utilisateur.Statut.ACTIF)
                .orElseThrow(() -> new AuthentificationRefuseeException("Compte indisponible"));
        j.remplacer(maintenant);
        return emettre(u, j.getFamille(), j.getAppareil(), j.isAvecMfa());
    }

    /** Déconnexion de l'appareil : la session entière est fermée. Sans effet si le jeton est inconnu. */
    @Transactional
    public void deconnecter(String jetonRenouvellement) {
        if (jetonRenouvellement == null) {
            return;
        }
        sessions.findByEmpreinte(Empreintes.sha256(jetonRenouvellement))
                .ifPresent(j -> revoquerFamille(j.getFamille(), Instant.now(horloge)));
    }

    /** Ferme toutes les sessions d'un utilisateur (mot de passe changé, compte suspendu). */
    @Transactional
    public int revoquerTout(UUID utilisateurId) {
        Instant maintenant = Instant.now(horloge);
        List<JetonRenouvellement> actifs = sessions.actifs(utilisateurId);
        actifs.forEach(j -> j.revoquer(maintenant));
        return actifs.size();
    }

    private void revoquerFamille(UUID famille, Instant maintenant) {
        sessions.findByFamille(famille).forEach(x -> x.revoquer(maintenant));
    }

    private Jetons emettre(Utilisateur u, UUID famille, String appareil, boolean avecMfa) {
        Instant maintenant = Instant.now(horloge);
        Instant expiration = maintenant.plus(proprietes.dureeJetonAcces());
        List<String> roles = u.getRoles().stream().sorted().toList();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(proprietes.emetteur())
                .subject(u.getId().toString())
                .audience(List.of("gilo"))
                .issuedAt(maintenant)
                .expiresAt(expiration)
                .id(UUID.randomUUID().toString())
                .claim("roles", roles)
                .claim("sid", famille.toString())
                .claim("amr", avecMfa ? List.of("pwd", "otp") : List.of("pwd"))
                .build();
        JwsHeader entete = JwsHeader.with(SignatureAlgorithm.ES256).keyId(cle.privee().getKeyID()).build();
        String acces = encodeur.encode(JwtEncoderParameters.from(entete, claims)).getTokenValue();

        String renouvellement = Empreintes.aleatoire();
        sessions.save(new JetonRenouvellement(u.getId(), Empreintes.sha256(renouvellement), famille, appareil, avecMfa,
                maintenant, maintenant.plus(proprietes.dureeSession())));
        return new Jetons(acces, renouvellement, proprietes.dureeJetonAcces().toSeconds(), roles, u.getId());
    }
}
