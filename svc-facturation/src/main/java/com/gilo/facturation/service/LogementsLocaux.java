package com.gilo.facturation.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gilo.commun.erreur.RessourceIntrouvableException;
import com.gilo.facturation.entite.LocationCopie;
import com.gilo.facturation.entite.LogementCopie;
import com.gilo.facturation.repository.CollaborateurCopieRepository;
import com.gilo.facturation.repository.LocationCopieRepository;
import com.gilo.facturation.repository.LogementCopieRepository;

/**
 * Informations sur les logements, locations et gestionnaires, lues dans les copies locales :
 * aucune requête vers le service Logements pendant la facturation ou un paiement.
 */
@Service
@Transactional(readOnly = true)
public class LogementsLocaux {

    private final LogementCopieRepository logements;
    private final LocationCopieRepository locations;
    private final CollaborateurCopieRepository collaborateurs;

    LogementsLocaux(LogementCopieRepository logements, LocationCopieRepository locations,
                    CollaborateurCopieRepository collaborateurs) {
        this.logements = logements;
        this.locations = locations;
        this.collaborateurs = collaborateurs;
    }

    public LogementResume logement(UUID logementId) {
        return copie(logementId).resume();
    }

    /** Bailleur ou collaborateur actif ; sinon 404, pour ne pas révéler l'existence du logement. */
    public void verifierGestion(UUID logementId, UUID utilisateurId) {
        LogementCopie l = copie(logementId);
        if (!l.getBailleurId().equals(utilisateurId)
                && !collaborateurs.existsByCollaborateurIdAndLogementId(utilisateurId, logementId)) {
            throw new RessourceIntrouvableException("Logement introuvable");
        }
    }

    public boolean estBailleur(UUID logementId, UUID utilisateurId) {
        return copie(logementId).getBailleurId().equals(utilisateurId);
    }

    public Optional<LocationResume> locationActive(UUID logementId) {
        return locations.findFirstByLogementIdAndFinIsNull(logementId).map(LocationCopie::resume);
    }

    public LocationResume location(UUID locationId) {
        return locations.findById(locationId).map(LocationCopie::resume)
                .orElseThrow(() -> new RessourceIntrouvableException("Location introuvable"));
    }

    public List<LogementResume> logementsOccupesActifs() {
        return logements.findByActifTrueAndOccupeTrue().stream().map(LogementCopie::resume).toList();
    }

    public Set<UUID> locationsDuLocataire(UUID utilisateurId) {
        return locations.findByLocataireId(utilisateurId).stream().map(LocationCopie::getId).collect(Collectors.toSet());
    }

    public List<UUID> gestionnaires(UUID logementId) {
        List<UUID> ids = new ArrayList<>();
        ids.add(copie(logementId).getBailleurId());
        collaborateurs.findByLogementId(logementId).forEach(c -> {
            if (!ids.contains(c.getCollaborateurId())) {
                ids.add(c.getCollaborateurId());
            }
        });
        return ids;
    }

    private LogementCopie copie(UUID logementId) {
        return logements.findById(logementId)
                .orElseThrow(() -> new RessourceIntrouvableException("Logement introuvable"));
    }
}
