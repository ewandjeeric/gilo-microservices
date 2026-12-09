package com.gilo.facturation.service;

import com.gilo.facturation.entite.Facture;
import com.gilo.facturation.repository.FactureRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.gilo.commun.evenements.PublicateurEvenements;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.gilo.commun.erreur.RegleMetierException;
import com.gilo.commun.planification.VerrouPlanification;
import com.gilo.commun.evenements.contrats.FactureEmise;
import com.gilo.facturation.domaine.Cadence;
import com.gilo.facturation.domaine.CalendrierFacturation;
import com.gilo.facturation.service.LocationResume;
import com.gilo.facturation.service.LogementResume;
import com.gilo.facturation.service.LogementsLocaux;

/**
 * Émission des factures : automatique chaque jour (J-7 avant l'échéance par défaut), manuelle à
 * la demande d'un gestionnaire, ou anticipée lorsqu'un paiement dépasse le total dû.
 */
@Service
public class EmissionService {

    private static final Logger LOG = LoggerFactory.getLogger(EmissionService.class);
    static final int JOURS_AVANT_RETARD = 1;

    private final FactureRepository factures;
    private final LogementsLocaux logements;
    private final ParametresService parametres;
    private final Numerotation numerotation;
    private final PublicateurEvenements evenements;
    private final VerrouPlanification verrou;
    private final TransactionTemplate nouvelleTransaction;
    private final Clock horloge;

    EmissionService(FactureRepository factures, LogementsLocaux logements, ParametresService parametres,
                    Numerotation numerotation, PublicateurEvenements evenements, VerrouPlanification verrou,
                    PlatformTransactionManager transactions, Clock horloge) {
        this.factures = factures;
        this.logements = logements;
        this.parametres = parametres;
        this.numerotation = numerotation;
        this.evenements = evenements;
        this.verrou = verrou;
        this.nouvelleTransaction = new TransactionTemplate(transactions);
        this.nouvelleTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.horloge = horloge;
    }

    /** Tâche quotidienne ; le verrou garantit une seule exécution si plusieurs instances tournent. */
    @Scheduled(cron = "${gilo.facturation.cron}", zone = "${gilo.fuseau}")
    public void emissionQuotidienne() {
        verrou.executerSiLibre("emission-factures", () -> {
            LocalDate aujourdhui = LocalDate.now(horloge);
            int total = 0;
            for (LogementResume l : logements.logementsOccupesActifs()) {
                try {
                    // Une transaction par logement : une erreur isolée ne bloque pas les autres
                    Integer n = nouvelleTransaction.execute(s -> emettreDues(l, aujourdhui).size());
                    total += n == null ? 0 : n;
                } catch (RuntimeException e) {
                    LOG.error("Émission impossible pour le logement {}", l.id(), e);
                }
            }
            LOG.info("Émission quotidienne : {} facture(s) émise(s)", total);
        });
    }

    /** Émission manuelle par un gestionnaire : factures dont la date d'émission est atteinte. */
    @Transactional
    public List<Facture> emettreManuellement(UUID logementId, UUID utilisateurId) {
        logements.verifierGestion(logementId, utilisateurId);
        LogementResume l = logements.logement(logementId);
        if (!l.actif()) {
            throw new RegleMetierException("Ce logement est désactivé");
        }
        List<Facture> emises = emettreDues(l, LocalDate.now(horloge));
        if (emises.isEmpty()) {
            throw new RegleMetierException("Aucune facture à émettre pour le moment");
        }
        return emises;
    }

    List<Facture> emettreDues(LogementResume l, LocalDate aujourdhui) {
        Optional<LocationResume> location = logements.locationActive(l.id());
        if (location.isEmpty()) {
            return List.of();
        }
        int joursAvant = parametres.de(l.id()).getJoursEmissionAvant();
        LocalDate premiere = premiereNonFacturee(l, location.get());
        List<Facture> emises = new ArrayList<>();
        for (LocalDate p : CalendrierFacturation.periodesAEmettre(premiere, l.cadence(), l.jourEcheance(),
                joursAvant, aujourdhui)) {
            emises.add(creer(l, location.get(), location.get().destinataire(), p, aujourdhui, false));
        }
        return emises;
    }

    /** Facture de la période suivant la dernière facturée, émise par anticipation. */
    Facture emettreAnticipee(LogementResume l, LocationResume location, String destinataire, LocalDate aujourdhui) {
        LocalDate periode = location == null
                ? factures.derniere(l.id()).map(EmissionService::suivante).orElse(l.cadence().debutPeriode(aujourdhui))
                : premiereNonFacturee(l, location);
        return creer(l, location, destinataire, periode, aujourdhui, true);
    }

    /**
     * Premier jour de la première période sans facture : celle qui suit la dernière facture, ou à défaut celle
     * du début de la location (1er du mois en mois, jour même en semaine ou en jour).
     */
    private LocalDate premiereNonFacturee(LogementResume l, LocationResume location) {
        LocalDate debutLocation = l.cadence().debutPeriode(location.debut());
        return factures.derniere(l.id()).map(EmissionService::suivante)
                .filter(p -> !p.isBefore(debutLocation))
                .orElse(debutLocation);
    }

    /** Période qui suit une facture, selon la durée enregistrée sur cette facture. */
    private static LocalDate suivante(Facture f) {
        return f.cadence().periodeSuivante(f.getPeriodeDebut());
    }

    private Facture creer(LogementResume l, LocationResume location, String destinataire, LocalDate periode,
                          LocalDate aujourdhui, boolean anticipee) {
        if (factures.existsByLogementIdAndPeriodeDebutAndStatutNot(l.id(), periode,
                com.gilo.facturation.entite.StatutFacture.ANNULEE)) {
            throw new RegleMetierException("La période du " + periode + " est déjà facturée");
        }
        Cadence cadence = l.cadence();
        Facture f = new Facture(numerotation.facture(), l.id(), location == null ? null : location.id(),
                location == null ? null : location.locataireId(), destinataire, periode, cadence,
                CalendrierFacturation.libelle(periode, cadence, Locale.FRENCH), aujourdhui,
                CalendrierFacturation.echeance(periode, cadence, l.jourEcheance()), l.loyer(), anticipee);
        f.recalculer(aujourdhui, JOURS_AVANT_RETARD);
        f = factures.save(f);
        evenements.publier(new FactureEmise(f.getId(), l.id(), f.getLocataireId(), f.getNumero(),
                f.getPeriodeLibelle(), f.getMontantDu(), f.getDateEcheance(), anticipee));
        return f;
    }
}
