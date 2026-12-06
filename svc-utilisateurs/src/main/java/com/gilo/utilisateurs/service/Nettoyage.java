package com.gilo.utilisateurs.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.gilo.commun.planification.VerrouPlanification;
import com.gilo.utilisateurs.entite.Utilisateur;
import com.gilo.utilisateurs.repository.CodeVerificationRepository;
import com.gilo.utilisateurs.repository.DefiMfaRepository;
import com.gilo.utilisateurs.repository.JetonRenouvellementRepository;
import com.gilo.utilisateurs.repository.UtilisateurRepository;

/** Ménage nocturne : inscriptions jamais vérifiées, codes, défis MFA et sessions expirés. */
@Component
class Nettoyage {

    private static final Logger LOG = LoggerFactory.getLogger(Nettoyage.class);

    private final UtilisateurRepository utilisateurs;
    private final CodeVerificationRepository codes;
    private final DefiMfaRepository defis;
    private final JetonRenouvellementRepository sessions;
    private final VerrouPlanification verrou;
    private final Clock horloge;

    Nettoyage(UtilisateurRepository utilisateurs, CodeVerificationRepository codes, DefiMfaRepository defis,
              JetonRenouvellementRepository sessions, VerrouPlanification verrou, Clock horloge) {
        this.utilisateurs = utilisateurs;
        this.codes = codes;
        this.defis = defis;
        this.sessions = sessions;
        this.verrou = verrou;
        this.horloge = horloge;
    }

    @Scheduled(cron = "0 30 3 * * *", zone = "${gilo.fuseau:Africa/Douala}")
    void nettoyer() {
        verrou.executerSiLibre("nettoyage-utilisateurs", () -> {
            Instant maintenant = Instant.now(horloge);
            var enAttente = utilisateurs.findByStatutAndCreeLeBefore(Utilisateur.Statut.EN_ATTENTE,
                    maintenant.minus(Duration.ofDays(1)));
            enAttente.forEach(u -> codes.supprimerPourUtilisateur(u.getId()));
            utilisateurs.deleteAll(enAttente);
            int c = codes.supprimerExpires(maintenant.minus(Duration.ofDays(1)));
            int d = defis.supprimerExpires(maintenant);
            int s = sessions.supprimerExpires(maintenant.minus(Duration.ofDays(7)));
            LOG.info("Nettoyage : {} inscriptions abandonnées, {} codes, {} défis MFA, {} sessions", enAttente.size(), c, d, s);
        });
    }
}
