package com.gilo.notifications.service;

import com.gilo.notifications.entite.Appareil;
import com.gilo.notifications.entite.Canal;
import com.gilo.notifications.entite.Notification;
import com.gilo.notifications.repository.AppareilRepository;
import com.gilo.notifications.repository.NotificationRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gilo.commun.erreur.RessourceIntrouvableException;
import com.gilo.commun.planification.VerrouPlanification;
import com.gilo.notifications.service.envoi.Expediteur;
import com.gilo.notifications.service.envoi.JetonPushInvalideException;

/** Création, envoi et nouvelles tentatives des notifications. */
@Service
public class NotificationService {

    private static final Logger LOG = LoggerFactory.getLogger(NotificationService.class);

    /** Au-delà, un message n'a plus d'intérêt (un code de vérification expire en 15 minutes). */
    private static final Duration FENETRE_RELANCE = Duration.ofHours(24);

    public enum Portee { APPLICATION, APPLICATION_ET_PUSH, APPLICATION_PUSH_ET_SMS }

    private final NotificationRepository notifications;
    private final AppareilRepository appareils;
    private final AnnuaireLocal annuaire;
    private final VerrouPlanification verrou;
    private final Clock horloge;
    private final int tentativesMax;
    private final Map<Canal, Expediteur> expediteurs = new EnumMap<>(Canal.class);

    NotificationService(NotificationRepository notifications, AppareilRepository appareils, AnnuaireLocal annuaire,
                        VerrouPlanification verrou, Clock horloge, List<Expediteur> tous,
                        @Value("${gilo.notifications.tentatives-max:3}") int tentativesMax) {
        this.notifications = notifications;
        this.appareils = appareils;
        this.annuaire = annuaire;
        this.verrou = verrou;
        this.horloge = horloge;
        this.tentativesMax = tentativesMax;
        // Un expéditeur réel l'emporte sur l'expéditeur de simulation du même canal
        tous.stream().sorted((a, b) -> Boolean.compare(b.simulation(), a.simulation()))
                .forEach(e -> expediteurs.put(e.canal(), e));
        expediteurs.forEach((c, e) -> LOG.info("Canal {} : {}", c, e.simulation() ? "simulation (journal)" : e.getClass().getSimpleName()));
    }

    /** Notifie un utilisateur inscrit sur les canaux de la portée demandée. */
    @Transactional
    public void notifierUtilisateur(UUID utilisateurId, String type, Textes.Message message, String lien, Portee portee) {
        if (utilisateurId == null) {
            return;
        }
        ContactLocal c = annuaire.contact(utilisateurId).orElse(null);
        if (c == null) {
            return;
        }
        Textes.Rendu r = message.rendre(c.langue());
        Instant maintenant = Instant.now(horloge);
        notifications.save(new Notification(utilisateurId, null, Canal.IN_APP, type, r.titre(), r.texte(), lien,
                false, maintenant));
        if (portee != Portee.APPLICATION) {
            for (Appareil a : appareils.findByUtilisateurId(utilisateurId)) {
                envoyer(notifications.save(new Notification(utilisateurId, a.getJetonPush(), Canal.PUSH, type,
                        r.titre(), r.texte(), lien, false, maintenant)));
            }
        }
        if (portee == Portee.APPLICATION_PUSH_ET_SMS && c.telephone() != null) {
            envoyer(notifications.save(new Notification(utilisateurId, c.telephone(), Canal.SMS, type, r.titre(),
                    r.texte(), lien, false, maintenant)));
        }
    }

    /** Message direct à un téléphone ou une adresse e-mail (personne pas encore inscrite). */
    @Transactional
    public void notifierContact(String contact, boolean parEmail, String type, Textes.Rendu r, boolean sensible) {
        envoyer(notifications.save(new Notification(null, contact, parEmail ? Canal.EMAIL : Canal.SMS, type,
                r.titre(), r.texte(), null, sensible, Instant.now(horloge))));
    }

    @Transactional(readOnly = true)
    public List<Notification> centre(UUID utilisateurId) {
        return notifications.findByDestinataireIdAndCanalOrderByCreeLeDesc(utilisateurId, Canal.IN_APP, Limit.of(100));
    }

    @Transactional(readOnly = true)
    public long nonLues(UUID utilisateurId) {
        return notifications.countByDestinataireIdAndCanalAndLueFalse(utilisateurId, Canal.IN_APP);
    }

    @Transactional
    public void marquerLue(UUID notificationId, UUID utilisateurId) {
        notifications.findById(notificationId).filter(n -> utilisateurId.equals(n.getDestinataireId()))
                .orElseThrow(() -> new RessourceIntrouvableException("Notification introuvable")).marquerLue();
    }

    @Transactional
    public void enregistrerAppareil(UUID utilisateurId, String jeton, String plateforme) {
        Instant maintenant = Instant.now(horloge);
        appareils.findByJetonPush(jeton).ifPresentOrElse(a -> a.rattacher(utilisateurId, plateforme, maintenant),
                () -> appareils.save(new Appareil(utilisateurId, jeton, plateforme, maintenant)));
    }

    @Transactional
    public void retirerAppareil(UUID utilisateurId, String jeton) {
        appareils.findByJetonPush(jeton).filter(a -> a.getUtilisateurId().equals(utilisateurId))
                .ifPresent(appareils::delete);
    }

    /** Nouvelle tentative des envois échoués des dernières 24 heures. */
    @Scheduled(cron = "${gilo.notifications.cron-relance}", zone = "${gilo.fuseau}")
    public void relancerEchecs() {
        verrou.executerSiLibre("relance-notifications", () -> notifications
                .findByStatutInAndCreeLeAfter(EnumSet.of(Notification.Statut.ECHEC),
                        Instant.now(horloge).minus(FENETRE_RELANCE))
                .forEach(this::envoyer));
    }

    private void envoyer(Notification n) {
        Expediteur e = expediteurs.get(n.getCanal());
        if (e == null) {
            n.echec("Aucun expéditeur pour le canal " + n.getCanal(), tentativesMax);
            return;
        }
        try {
            e.envoyer(n.getContact(), n.getTitre(), n.getMessage(), n.getLien());
            n.reussite(Instant.now(horloge));
        } catch (JetonPushInvalideException ex) {
            // Application désinstallée ou jeton renouvelé : on oublie ce téléphone, sans nouvelle tentative
            LOG.info("Jeton push périmé, appareil retiré ({})", n.getId());
            appareils.findByJetonPush(n.getContact()).ifPresent(appareils::delete);
            n.echec(ex.getMessage(), 0);
        } catch (RuntimeException ex) {
            LOG.warn("Échec d'envoi {} ({}) : {}", n.getId(), n.getCanal(), ex.getMessage());
            n.echec(ex.getMessage(), tentativesMax);
        }
    }
}
