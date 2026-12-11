package com.gilo.notifications.service;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.gilo.commun.evenements.EcouteEvenement;
import com.gilo.commun.evenements.contrats.CollaborationActivee;
import com.gilo.commun.evenements.contrats.CollaborationRetiree;
import com.gilo.commun.evenements.contrats.ContactModifie;
import com.gilo.commun.evenements.contrats.LogementInfos;
import com.gilo.commun.evenements.contrats.LogementSupprime;
import com.gilo.commun.evenements.contrats.UtilisateurInscrit;
import com.gilo.notifications.entite.CollaborateurCopie;
import com.gilo.notifications.entite.ContactCopie;
import com.gilo.notifications.entite.LogementCopie;
import com.gilo.notifications.repository.CollaborateurCopieRepository;
import com.gilo.notifications.repository.ContactCopieRepository;
import com.gilo.notifications.repository.LogementCopieRepository;

/** Tient à jour les copies locales : contacts, logements et collaborateurs. */
@Component
class EcouteurCopies {

    private final ContactCopieRepository contacts;
    private final LogementCopieRepository logements;
    private final CollaborateurCopieRepository collaborateurs;

    EcouteurCopies(ContactCopieRepository contacts, LogementCopieRepository logements,
                   CollaborateurCopieRepository collaborateurs) {
        this.contacts = contacts;
        this.logements = logements;
        this.collaborateurs = collaborateurs;
    }

    @EcouteEvenement
    void inscrit(UtilisateurInscrit e) {
        contact(e.utilisateurId(), e.prenom(), e.nom(), e.telephone(), e.email(), e.langue());
    }

    @EcouteEvenement
    void contactModifie(ContactModifie e) {
        contact(e.utilisateurId(), e.prenom(), e.nom(), e.telephone(), e.email(), e.langue());
    }

    @EcouteEvenement(types = {"LogementCree", "LogementModifie"})
    void logement(LogementInfos e) {
        LogementCopie l = logements.findById(e.logementId()).orElseGet(() -> new LogementCopie(e.logementId()));
        l.mettreAJour(e.bailleurId(), e.nom(), e.devise());
        logements.save(l);
    }

    @EcouteEvenement
    void logementSupprime(LogementSupprime e) {
        collaborateurs.supprimerLogement(e.logementId());
        logements.deleteById(e.logementId());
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

    private void contact(UUID id, String prenom, String nom, String telephone, String email, String langue) {
        ContactCopie c = contacts.findById(id).orElseGet(() -> new ContactCopie(id));
        c.mettreAJour(prenom, nom, telephone, email, langue);
        contacts.save(c);
    }
}
