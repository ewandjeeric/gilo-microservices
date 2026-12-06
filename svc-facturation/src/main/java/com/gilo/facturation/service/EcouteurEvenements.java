package com.gilo.facturation.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

import org.springframework.stereotype.Component;

import com.gilo.commun.evenements.EcouteEvenement;
import com.gilo.commun.evenements.contrats.CollaborationActivee;
import com.gilo.commun.evenements.contrats.CollaborationRetiree;
import com.gilo.commun.evenements.contrats.ContactModifie;
import com.gilo.commun.evenements.contrats.LocationDemarree;
import com.gilo.commun.evenements.contrats.LocationTerminee;
import com.gilo.commun.evenements.contrats.LogementInfos;
import com.gilo.commun.evenements.contrats.LogementSupprime;
import com.gilo.commun.evenements.contrats.UtilisateurInscrit;
import com.gilo.facturation.entite.CollaborateurCopie;
import com.gilo.facturation.entite.ContactCopie;
import com.gilo.facturation.entite.LocationCopie;
import com.gilo.facturation.entite.LogementCopie;
import com.gilo.facturation.entite.StatutFacture;
import com.gilo.facturation.repository.CollaborateurCopieRepository;
import com.gilo.facturation.repository.ContactCopieRepository;
import com.gilo.facturation.repository.FactureRepository;
import com.gilo.facturation.repository.LocationCopieRepository;
import com.gilo.facturation.repository.LogementCopieRepository;

/** Copies locales des services Logements et Utilisateurs, et effets métier des événements reçus. */
@Component
class EcouteurEvenements {

    private final LogementCopieRepository logements;
    private final LocationCopieRepository locations;
    private final CollaborateurCopieRepository collaborateurs;
    private final ContactCopieRepository contacts;
    private final FactureRepository factures;
    private final Clock horloge;

    EcouteurEvenements(LogementCopieRepository logements, LocationCopieRepository locations,
                       CollaborateurCopieRepository collaborateurs, ContactCopieRepository contacts,
                       FactureRepository factures, Clock horloge) {
        this.logements = logements;
        this.locations = locations;
        this.collaborateurs = collaborateurs;
        this.contacts = contacts;
        this.factures = factures;
        this.horloge = horloge;
    }

    @EcouteEvenement(types = {"LogementCree", "LogementModifie"})
    void logement(LogementInfos e) {
        LogementCopie l = logements.findById(e.logementId()).orElseGet(() -> new LogementCopie(e.logementId()));
        l.appliquer(e);
        logements.save(l);
    }

    @EcouteEvenement
    void logementSupprime(LogementSupprime e) {
        collaborateurs.supprimerLogement(e.logementId());
        logements.deleteById(e.logementId());
    }

    @EcouteEvenement
    void locationDemarree(LocationDemarree e) {
        if (!locations.existsById(e.locationId())) {
            locations.save(new LocationCopie(e.locationId(), e.logementId(), e.locataireId(), e.nomOccupant(),
                    e.telephoneOccupant(), e.debut()));
        }
    }

    /**
     * Fin de location : les factures non payées des périodes qui commencent après le départ sont
     * annulées ; celles déjà payées (avance) restent visibles et sont à régulariser.
     */
    @EcouteEvenement
    void locationTerminee(LocationTerminee e) {
        LocalDate fin = e.fin() == null ? LocalDate.now(horloge) : e.fin();
        locations.findById(e.locationId()).ifPresent(l -> l.terminer(fin));
        factures.findByLogementIdOrderByPeriodeDebutDesc(e.logementId()).stream()
                .filter(f -> e.locationId().equals(f.getLocationId()))
                .filter(f -> f.getStatut() == StatutFacture.EMISE && f.getMontantPaye() == 0)
                .filter(f -> f.getPeriodeDebut().isAfter(fin))
                .forEach(f -> f.annuler("Départ du locataire le " + fin, e.auteurId(), Instant.now(horloge)));
    }

    @EcouteEvenement
    void collaborationActivee(CollaborationActivee e) {
        collaborateurs.supprimerCollaboration(e.collaborationId());
        collaborateurs.flush();
        e.logements().forEach(id -> collaborateurs.save(new CollaborateurCopie(e.collaborationId(), id, e.collaborateurId())));
    }

    @EcouteEvenement
    void collaborationRetiree(CollaborationRetiree e) {
        collaborateurs.supprimerCollaboration(e.collaborationId());
    }

    @EcouteEvenement
    void inscrit(UtilisateurInscrit e) {
        contact(e.utilisateurId(), e.prenom(), e.nom(), e.telephone(), e.email(), e.langue());
    }

    @EcouteEvenement
    void contactModifie(ContactModifie e) {
        contact(e.utilisateurId(), e.prenom(), e.nom(), e.telephone(), e.email(), e.langue());
    }

    private void contact(java.util.UUID id, String prenom, String nom, String telephone, String email, String langue) {
        ContactCopie c = contacts.findById(id).orElseGet(() -> new ContactCopie(id));
        c.mettreAJour(prenom, nom, telephone, email, langue);
        contacts.save(c);
    }
}
