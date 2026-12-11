package com.gilo.notifications.service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gilo.notifications.repository.CollaborateurCopieRepository;
import com.gilo.notifications.repository.LogementCopieRepository;

/** Nom et gestionnaires des logements, lus dans les copies locales. */
@Service
@Transactional(readOnly = true)
public class LogementsLocaux {

    private final LogementCopieRepository logements;
    private final CollaborateurCopieRepository collaborateurs;

    LogementsLocaux(LogementCopieRepository logements, CollaborateurCopieRepository collaborateurs) {
        this.logements = logements;
        this.collaborateurs = collaborateurs;
    }

    /** Si la copie n'est pas encore arrivée, le message parle simplement de « votre logement ». */
    public LogementResume logement(UUID logementId) {
        return logements.findById(logementId).map(l -> new LogementResume(l.getId(), l.getBailleurId(), l.getNom(), l.getDevise()))
                .orElse(new LogementResume(logementId, null, "votre logement", null));
    }

    /** Bailleur puis collaborateurs actifs du logement. */
    public List<UUID> gestionnaires(UUID logementId) {
        List<UUID> ids = new ArrayList<>();
        logements.findById(logementId).ifPresent(l -> ids.add(l.getBailleurId()));
        collaborateurs.findByLogementId(logementId).forEach(c -> {
            if (!ids.contains(c.getCollaborateurId())) {
                ids.add(c.getCollaborateurId());
            }
        });
        return ids;
    }
}
