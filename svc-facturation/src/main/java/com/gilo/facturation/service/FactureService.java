package com.gilo.facturation.service;

import com.gilo.facturation.entite.Facture;
import com.gilo.facturation.repository.FactureRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gilo.commun.erreur.RessourceIntrouvableException;
import com.gilo.commun.journal.Journal;
import com.gilo.facturation.service.LogementsLocaux;

/** Consultation et annulation des factures. */
@Service
public class FactureService {

    private final FactureRepository factures;
    private final LogementsLocaux logements;
    private final Journal journal;
    private final Clock horloge;

    FactureService(FactureRepository factures, LogementsLocaux logements, Journal journal, Clock horloge) {
        this.factures = factures;
        this.logements = logements;
        this.journal = journal;
        this.horloge = horloge;
    }

    @Transactional(readOnly = true)
    public List<Facture> duLogement(UUID logementId, UUID utilisateurId) {
        logements.verifierGestion(logementId, utilisateurId);
        return factures.findByLogementIdOrderByPeriodeDebutDesc(logementId);
    }

    /** Le locataire ne voit que les factures de ses propres locations, pas celles du locataire suivant. */
    @Transactional(readOnly = true)
    public List<Facture> duLocataire(UUID utilisateurId) {
        Set<UUID> mesLocations = logements.locationsDuLocataire(utilisateurId);
        return mesLocations.isEmpty() ? List.of() : factures.findByLocationIdInOrderByPeriodeDebutDesc(mesLocations);
    }

    @Transactional(readOnly = true)
    public Facture consulter(UUID factureId, UUID utilisateurId) {
        Facture f = factures.findById(factureId)
                .orElseThrow(() -> new RessourceIntrouvableException("Facture introuvable"));
        boolean locataire = f.getLocationId() != null
                && logements.locationsDuLocataire(utilisateurId).contains(f.getLocationId());
        if (!locataire) {
            logements.verifierGestion(f.getLogementId(), utilisateurId);
        }
        return f;
    }

    @Transactional
    public Facture annuler(UUID factureId, UUID utilisateurId, String motif) {
        Facture f = factures.findById(factureId)
                .orElseThrow(() -> new RessourceIntrouvableException("Facture introuvable"));
        logements.verifierGestion(f.getLogementId(), utilisateurId);
        f.annuler(motif, utilisateurId, Instant.now(horloge));
        journal.tracer(utilisateurId, "ANNULATION_FACTURE", "facture:" + f.getNumero(), motif);
        return f;
    }
}
