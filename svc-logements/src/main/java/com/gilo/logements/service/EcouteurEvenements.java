package com.gilo.logements.service;

import java.time.Clock;
import java.time.Instant;

import org.springframework.stereotype.Component;

import com.gilo.commun.evenements.EcouteEvenement;
import com.gilo.commun.evenements.contrats.CollaborationActivee;
import com.gilo.commun.evenements.contrats.CollaborationRetiree;
import com.gilo.commun.evenements.contrats.ContactModifie;
import com.gilo.commun.evenements.contrats.FactureEmise;
import com.gilo.commun.evenements.contrats.PaiementEnregistre;
import com.gilo.commun.evenements.contrats.UtilisateurInscrit;
import com.gilo.logements.entite.CollaborateurLogement;
import com.gilo.logements.entite.LogementFacture;
import com.gilo.logements.entite.UtilisateurConnu;
import com.gilo.logements.repository.CollaborateurLogementRepository;
import com.gilo.logements.repository.LogementFactureRepository;
import com.gilo.logements.repository.LogementRepository;
import com.gilo.logements.repository.UtilisateurConnuRepository;

/** Met à jour les copies locales à partir des événements des services Utilisateurs et Facturation. */
@Component
class EcouteurEvenements {

    private final UtilisateurConnuRepository utilisateurs;
    private final CollaborateurLogementRepository collaborateurs;
    private final LogementFactureRepository factures;
    private final LogementRepository logements;
    private final Clock horloge;

    EcouteurEvenements(UtilisateurConnuRepository utilisateurs, CollaborateurLogementRepository collaborateurs,
                       LogementFactureRepository factures, LogementRepository logements, Clock horloge) {
        this.utilisateurs = utilisateurs;
        this.collaborateurs = collaborateurs;
        this.factures = factures;
        this.logements = logements;
        this.horloge = horloge;
    }

    @EcouteEvenement
    void inscrit(UtilisateurInscrit e) {
        contact(e.utilisateurId(), e.prenom(), e.nom(), e.telephone(), e.email());
    }

    @EcouteEvenement
    void contactModifie(ContactModifie e) {
        contact(e.utilisateurId(), e.prenom(), e.nom(), e.telephone(), e.email());
    }

    /** Remplace les logements confiés par cette collaboration (seuls ceux du bailleur sont retenus). */
    @EcouteEvenement
    void collaborationActivee(CollaborationActivee e) {
        collaborateurs.supprimerCollaboration(e.collaborationId());
        collaborateurs.flush();
        e.logements().stream()
                .filter(id -> logements.findById(id).map(l -> l.getBailleurId().equals(e.bailleurId())).orElse(false))
                .forEach(id -> collaborateurs.save(new CollaborateurLogement(e.collaborationId(), id,
                        e.collaborateurId(), e.bailleurId())));
    }

    @EcouteEvenement
    void collaborationRetiree(CollaborationRetiree e) {
        collaborateurs.supprimerCollaboration(e.collaborationId());
    }

    @EcouteEvenement
    void factureEmise(FactureEmise e) {
        marquerFacture(e.logementId());
    }

    @EcouteEvenement
    void paiement(PaiementEnregistre e) {
        marquerFacture(e.logementId());
    }

    private void marquerFacture(java.util.UUID logementId) {
        if (!factures.existsById(logementId)) {
            factures.save(new LogementFacture(logementId, Instant.now(horloge)));
        }
    }

    private void contact(java.util.UUID id, String prenom, String nom, String telephone, String email) {
        UtilisateurConnu u = utilisateurs.findById(id).orElseGet(() -> utilisateurs.save(new UtilisateurConnu(id)));
        u.mettreAJour(prenom, nom, telephone, email);
    }
}
