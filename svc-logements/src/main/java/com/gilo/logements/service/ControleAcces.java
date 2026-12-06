package com.gilo.logements.service;

import com.gilo.logements.entite.Logement;
import com.gilo.logements.repository.CollaborateurLogementRepository;
import com.gilo.logements.repository.LogementRepository;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.gilo.commun.erreur.AccesRefuseException;
import com.gilo.commun.erreur.RessourceIntrouvableException;

/** Règles d'accès aux logements : bailleur propriétaire ou collaborateur actif (copie locale des collaborations). */
@Component
class ControleAcces {

    private final LogementRepository logements;
    private final CollaborateurLogementRepository collaborations;

    ControleAcces(LogementRepository logements, CollaborateurLogementRepository collaborations) {
        this.logements = logements;
        this.collaborations = collaborations;
    }

    Logement charger(UUID logementId) {
        return logements.findById(logementId)
                .orElseThrow(() -> new RessourceIntrouvableException("Logement introuvable"));
    }

    /** Bailleur ou collaborateur actif sur ce logement. */
    Logement gestion(UUID logementId, UUID utilisateurId) {
        Logement l = charger(logementId);
        if (!peutGerer(l, utilisateurId)) {
            // 404 plutôt que 403 : on ne révèle pas l'existence du logement
            throw new RessourceIntrouvableException("Logement introuvable");
        }
        return l;
    }

    /** Actions réservées au bailleur : suppression, désactivation, statut public, invitations. */
    Logement bailleur(UUID logementId, UUID utilisateurId) {
        Logement l = gestion(logementId, utilisateurId);
        if (!l.getBailleurId().equals(utilisateurId)) {
            throw new AccesRefuseException("Action réservée au bailleur du logement");
        }
        return l;
    }

    boolean peutGerer(Logement l, UUID utilisateurId) {
        return l.getBailleurId().equals(utilisateurId)
                || collaborations.existsByCollaborateurIdAndLogementIdAndBailleurId(utilisateurId, l.getId(), l.getBailleurId());
    }
}
