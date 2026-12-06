package com.gilo.utilisateurs.service;

import org.springframework.stereotype.Component;

import com.gilo.commun.evenements.EcouteEvenement;
import com.gilo.commun.evenements.contrats.LogementInfos;
import com.gilo.commun.evenements.contrats.LogementSupprime;
import com.gilo.utilisateurs.entite.LogementConnu;
import com.gilo.utilisateurs.repository.LogementConnuRepository;

/** Tient à jour la copie locale des logements (propriétaire et état actif). */
@Component
class EcouteurLogements {

    private final LogementConnuRepository logements;
    private final CollaborationService collaborations;

    EcouteurLogements(LogementConnuRepository logements, CollaborationService collaborations) {
        this.logements = logements;
        this.collaborations = collaborations;
    }

    @EcouteEvenement(types = {"LogementCree", "LogementModifie"})
    void logement(LogementInfos e) {
        logements.findById(e.logementId()).ifPresentOrElse(
                l -> l.mettreAJour(e.bailleurId(), e.nom(), e.actif()),
                () -> logements.save(new LogementConnu(e.logementId(), e.bailleurId(), e.nom(), e.actif())));
    }

    @EcouteEvenement
    void supprime(LogementSupprime e) {
        logements.deleteById(e.logementId());
        collaborations.oublierLogement(e.logementId());
    }
}
