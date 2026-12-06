package com.gilo.utilisateurs.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gilo.commun.Contacts;
import com.gilo.commun.erreur.RegleMetierException;
import com.gilo.commun.erreur.RessourceIntrouvableException;
import com.gilo.commun.evenements.PublicateurEvenements;
import com.gilo.commun.evenements.contrats.CollaborationActivee;
import com.gilo.commun.evenements.contrats.CollaborationRetiree;
import com.gilo.commun.evenements.contrats.InvitationCollaborateur;
import com.gilo.commun.journal.Journal;
import com.gilo.commun.securite.Roles;
import com.gilo.utilisateurs.entite.Collaboration;
import com.gilo.utilisateurs.entite.Utilisateur;
import com.gilo.utilisateurs.repository.CollaborationRepository;
import com.gilo.utilisateurs.repository.LogementConnuRepository;
import com.gilo.utilisateurs.repository.UtilisateurRepository;

/**
 * Collaborateurs d'un bailleur (UC-06, phase 1). Les services Logements et Facturation reçoivent
 * la liste des logements confiés par les événements CollaborationActivee et CollaborationRetiree.
 */
@Service
public class CollaborationService {

    private static final Duration VALIDITE_INVITATION = Duration.ofDays(7);

    private final CollaborationRepository collaborations;
    private final LogementConnuRepository logements;
    private final UtilisateurRepository utilisateurs;
    private final PublicateurEvenements evenements;
    private final Journal journal;
    private final Clock horloge;

    CollaborationService(CollaborationRepository collaborations, LogementConnuRepository logements,
                         UtilisateurRepository utilisateurs, PublicateurEvenements evenements, Journal journal,
                         Clock horloge) {
        this.collaborations = collaborations;
        this.logements = logements;
        this.utilisateurs = utilisateurs;
        this.evenements = evenements;
        this.journal = journal;
        this.horloge = horloge;
    }

    @Transactional
    public Collaboration inviter(UUID bailleurId, String contact, String prenom, String nom,
                                 Collaboration.Fonction fonction, Set<UUID> confies) {
        verifierPropriete(bailleurId, confies);
        Instant maintenant = Instant.now(horloge);
        Collaboration c = collaborations.save(new Collaboration(bailleurId, Contacts.normaliser(contact), prenom, nom,
                fonction == null ? Collaboration.Fonction.AUTRE : fonction, confies, Empreintes.aleatoire(),
                maintenant.plus(VALIDITE_INVITATION), maintenant));
        Utilisateur bailleur = utilisateurs.findById(bailleurId).orElse(null);
        evenements.publier(new InvitationCollaborateur(c.getContactInvite(),
                bailleur == null ? "Votre bailleur" : bailleur.nomComplet(), c.getJeton(),
                bailleur == null ? "fr" : bailleur.getLangue()));
        journal.tracer(bailleurId, "INVITATION_COLLABORATEUR", "collaboration:" + c.getId(), c.getContactInvite());
        return c;
    }

    /** Le rôle collaborateur figurera dans le prochain jeton d'accès (renouvellement ou connexion). */
    @Transactional
    public Collaboration accepter(String jeton, UUID utilisateurId) {
        Collaboration c = collaborations.findByJeton(jeton)
                .orElseThrow(() -> new RessourceIntrouvableException("Invitation introuvable"));
        c.accepter(utilisateurId, Instant.now(horloge));
        utilisateurs.findById(utilisateurId)
                .orElseThrow(() -> new RessourceIntrouvableException("Compte introuvable"))
                .ajouterRole(Roles.COLLABORATEUR);
        annoncer(c);
        journal.tracer(utilisateurId, "ACCEPTATION_INVITATION", "collaboration:" + c.getId(), null);
        return c;
    }

    @Transactional
    public Collaboration modifierLogements(UUID collaborationId, UUID bailleurId, Set<UUID> confies) {
        Collaboration c = duBailleur(collaborationId, bailleurId);
        verifierPropriete(bailleurId, confies);
        c.modifierLogements(confies);
        if (c.getStatut() == Collaboration.Statut.ACTIF) {
            annoncer(c);
        }
        journal.tracer(bailleurId, "CHANGEMENT_DROITS_COLLABORATEUR", "collaboration:" + c.getId(), confies.toString());
        return c;
    }

    @Transactional
    public void retirer(UUID collaborationId, UUID bailleurId) {
        Collaboration c = duBailleur(collaborationId, bailleurId);
        boolean etaitActive = c.getStatut() == Collaboration.Statut.ACTIF;
        c.retirer();
        if (etaitActive) {
            evenements.publier(new CollaborationRetiree(c.getId(), c.getBailleurId(), c.getCollaborateurId()));
        }
        journal.tracer(bailleurId, "RETRAIT_COLLABORATEUR", "collaboration:" + c.getId(), null);
    }

    @Transactional(readOnly = true)
    public List<Collaboration> duBailleur(UUID bailleurId) {
        return collaborations.findByBailleurIdOrderByCreeLeDesc(bailleurId);
    }

    /** Un logement supprimé disparaît des collaborations qui le confiaient. */
    @Transactional
    public void oublierLogement(UUID logementId) {
        collaborations.confiant(logementId).forEach(c -> {
            Set<UUID> restants = new java.util.HashSet<>(c.getLogements());
            restants.remove(logementId);
            c.modifierLogements(restants);
        });
    }

    private void annoncer(Collaboration c) {
        evenements.publier(new CollaborationActivee(c.getId(), c.getBailleurId(), c.getCollaborateurId(),
                Set.copyOf(c.getLogements())));
    }

    /** Seul le bailleur propriétaire peut confier ses logements actifs (copie locale du service Logements). */
    private void verifierPropriete(UUID bailleurId, Set<UUID> confies) {
        if (confies == null || confies.isEmpty()) {
            throw new RegleMetierException("Confiez au moins un logement au collaborateur");
        }
        for (UUID id : confies) {
            boolean autorise = logements.findById(id)
                    .map(l -> l.getBailleurId().equals(bailleurId) && l.isActif()).orElse(false);
            if (!autorise) {
                throw new RessourceIntrouvableException("Logement introuvable : " + id);
            }
        }
    }

    private Collaboration duBailleur(UUID collaborationId, UUID bailleurId) {
        return collaborations.findById(collaborationId).filter(c -> c.getBailleurId().equals(bailleurId))
                .orElseThrow(() -> new RessourceIntrouvableException("Collaboration introuvable"));
    }
}
