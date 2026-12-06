package com.gilo.logements.service;

import com.gilo.logements.entite.Location;
import com.gilo.logements.entite.Logement;
import com.gilo.logements.repository.LocationRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gilo.commun.erreur.ConflitException;
import com.gilo.commun.erreur.RegleMetierException;
import com.gilo.commun.erreur.RessourceIntrouvableException;
import com.gilo.commun.journal.Journal;
import com.gilo.commun.Contacts;
import com.gilo.commun.evenements.PublicateurEvenements;
import com.gilo.commun.evenements.contrats.LocationTerminee;
import com.gilo.logements.entite.UtilisateurConnu;
import com.gilo.logements.repository.UtilisateurConnuRepository;

/** Association d'un locataire à un logement et fin de location. */
@Service
public class LocationService {

    private final LocationRepository locations;
    private final ControleAcces acces;
    private final UtilisateurConnuRepository utilisateurs;
    private final PublicateurEvenements evenements;
    private final Journal journal;
    private final Clock horloge;

    LocationService(LocationRepository locations, ControleAcces acces, UtilisateurConnuRepository utilisateurs,
                    PublicateurEvenements evenements, Journal journal, Clock horloge) {
        this.locations = locations;
        this.acces = acces;
        this.utilisateurs = utilisateurs;
        this.evenements = evenements;
        this.journal = journal;
        this.horloge = horloge;
    }

    /**
     * Associe un occupant. S'il est inscrit sur GILO (contact reconnu), il voit ses factures ;
     * sinon le bailleur saisit son nom et encaisse pour lui (paiement sans locataire associé).
     */
    @Transactional
    public Location associer(UUID logementId, UUID utilisateurId, String contactLocataire, String nomOccupant,
                             String telephoneOccupant, LocalDate debut) {
        Logement l = acces.gestion(logementId, utilisateurId);
        if (!l.isActif()) {
            throw new RegleMetierException("Ce logement est désactivé");
        }
        // Locataire unique (RG-8)
        if (locations.findByLogementIdAndStatut(logementId, Location.Statut.ACTIVE).isPresent()) {
            throw new ConflitException("Ce logement a déjà un locataire actif");
        }
        UUID locataireId = null;
        String nom = nomOccupant;
        if (contactLocataire != null && !contactLocataire.isBlank()) {
            UtilisateurConnu locataire = rechercher(contactLocataire)
                    .orElseThrow(() -> new RessourceIntrouvableException("Aucun utilisateur GILO avec ce contact"));
            locataireId = locataire.getId();
            if (locataireId.equals(l.getBailleurId())) {
                throw new RegleMetierException("Le bailleur ne peut pas être locataire de son propre logement");
            }
            if (nom == null || nom.isBlank()) {
                nom = locataire.nomComplet();
            }
        }
        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("Indiquez le contact d'un utilisateur GILO ou le nom de l'occupant");
        }
        Location loc = locations.save(new Location(logementId, locataireId, nom, telephoneOccupant,
                debut == null ? LocalDate.now(horloge) : debut));
        l.occuper();
        evenements.publier(loc.demarrage());
        evenements.publier("LogementModifie", l.infos());
        journal.tracer(utilisateurId, "ASSOCIATION_LOCATAIRE", "logement:" + logementId, nom);
        return loc;
    }

    /** Fin de location, signalée par un gestionnaire du logement ou par le locataire lui-même. */
    @Transactional
    public Location terminer(UUID locationId, UUID utilisateurId, LocalDate date) {
        Location loc = locations.findById(locationId)
                .orElseThrow(() -> new RessourceIntrouvableException("Location introuvable"));
        Logement l = acces.charger(loc.getLogementId());
        boolean parLocataire = utilisateurId.equals(loc.getLocataireId());
        if (!parLocataire && !acces.peutGerer(l, utilisateurId)) {
            throw new RessourceIntrouvableException("Location introuvable");
        }
        loc.terminer(date == null ? LocalDate.now(horloge) : date);
        l.liberer();
        journal.tracer(utilisateurId, "FIN_LOCATION", "location:" + locationId, null);
        evenements.publier(new LocationTerminee(locationId, l.getId(), loc.getFin(), utilisateurId, parLocataire));
        evenements.publier("LogementModifie", l.infos());
        return loc;
    }

    @Transactional(readOnly = true)
    public List<Location> historique(UUID logementId, UUID utilisateurId) {
        acces.gestion(logementId, utilisateurId);
        return locations.findByLogementIdOrderByDebutDesc(logementId);
    }

    @Transactional(readOnly = true)
    public List<Location> mesLocations(UUID locataireId) {
        return locations.findByLocataireIdOrderByDebutDesc(locataireId);
    }

    @Transactional(readOnly = true)
    public Optional<Location> active(UUID logementId) {
        return locations.findByLogementIdAndStatut(logementId, Location.Statut.ACTIVE);
    }

    private java.util.Optional<UtilisateurConnu> rechercher(String contact) {
        String c;
        try {
            c = Contacts.normaliser(contact);
        } catch (IllegalArgumentException e) {
            throw new RegleMetierException("Contact invalide : " + contact);
        }
        return Contacts.estEmail(c) ? utilisateurs.findByEmail(c) : utilisateurs.findByTelephone(c);
    }
}
