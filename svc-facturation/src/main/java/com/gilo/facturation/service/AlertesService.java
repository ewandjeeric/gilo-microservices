package com.gilo.facturation.service;

import com.gilo.facturation.entite.AlerteEnvoyee;
import com.gilo.facturation.entite.Facture;
import com.gilo.facturation.repository.AlerteEnvoyeeRepository;
import com.gilo.facturation.repository.FactureRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.gilo.commun.evenements.PublicateurEvenements;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.gilo.commun.planification.VerrouPlanification;
import com.gilo.commun.evenements.contrats.AlerteFacture;
import com.gilo.facturation.domaine.PolitiqueAlertes;

/**
 * Tâche quotidienne : met à jour les statuts (EN_RETARD) puis déclenche les rappels et
 * relances. Chaque alerte est tracée pour ne jamais être envoyée deux fois le même jour.
 */
@Service
class AlertesService {

    private static final Logger LOG = LoggerFactory.getLogger(AlertesService.class);

    private final FactureRepository factures;
    private final AlerteEnvoyeeRepository alertes;
    private final ParametresService parametres;
    private final PublicateurEvenements evenements;
    private final VerrouPlanification verrou;
    private final Clock horloge;

    AlertesService(FactureRepository factures, AlerteEnvoyeeRepository alertes, ParametresService parametres,
                   PublicateurEvenements evenements, VerrouPlanification verrou, Clock horloge) {
        this.factures = factures;
        this.alertes = alertes;
        this.parametres = parametres;
        this.evenements = evenements;
        this.verrou = verrou;
        this.horloge = horloge;
    }

    /** Une heure après l'émission, pour inclure les factures émises le matin même. */
    @Scheduled(cron = "0 0 9 * * *", zone = "${gilo.fuseau}")
    public void alertesQuotidiennes() {
        verrou.executerSiLibre("alertes-factures", () -> {
            LocalDate aujourdhui = LocalDate.now(horloge);
            Map<UUID, PolitiqueAlertes.Parametres> cache = new HashMap<>();
            int n = 0;
            for (Facture f : factures.findByStatutIn(PaiementService.OUVERTES)) {
                f.recalculer(aujourdhui, EmissionService.JOURS_AVANT_RETARD);
                PolitiqueAlertes.Parametres p = cache.computeIfAbsent(f.getLogementId(),
                        id -> parametres.de(id).alertes());
                var type = PolitiqueAlertes.alerteDuJour(f.getDateEcheance(), f.resteAPayer(), aujourdhui, p);
                if (type.isPresent() && !alertes.existsByFactureIdAndTypeAndJour(f.getId(), type.get(), aujourdhui)) {
                    alertes.save(new AlerteEnvoyee(f.getId(), type.get(), aujourdhui));
                    AlerteFacture alerte = new AlerteFacture(type.get(), f.getId(), f.getLogementId(),
                            f.getLocataireId(), f.getNumero(), f.getPeriodeLibelle(), f.resteAPayer(),
                            f.getDateEcheance());
                    // Publié sous le type RappelEcheance ou RelanceImpaye (dossier d'analyse, 7.4)
                    evenements.publier(alerte.typeEvenement(), alerte);
                    n++;
                }
            }
            LOG.info("Alertes de facturation déclenchées : {}", n);
        });
    }
}
