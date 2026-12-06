package com.gilo.facturation.service;

import com.gilo.facturation.entite.ParametreFacturation;
import com.gilo.facturation.repository.ParametreFacturationRepository;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gilo.commun.erreur.AccesRefuseException;
import com.gilo.facturation.service.LogementsLocaux;

/** Délais d'émission et d'alertes d'un logement (valeurs par défaut si le bailleur n'a rien changé). */
@Service
public class ParametresService {

    public record Delais(int joursEmissionAvant, int joursRappelAvant, boolean rappelJourMeme,
                         int joursPremiereRelance, int intervalleRelance) {
    }

    private final ParametreFacturationRepository parametres;
    private final ProprietesFacturation defauts;
    private final LogementsLocaux logements;

    ParametresService(ParametreFacturationRepository parametres, ProprietesFacturation defauts,
                      LogementsLocaux logements) {
        this.parametres = parametres;
        this.defauts = defauts;
        this.logements = logements;
    }

    @Transactional(readOnly = true)
    public ParametreFacturation de(UUID logementId) {
        return parametres.findById(logementId).orElseGet(() -> new ParametreFacturation(logementId,
                defauts.joursEmissionAvant(), defauts.joursRappelAvant(), defauts.rappelJourMeme(),
                defauts.joursPremiereRelance(), defauts.intervalleRelance()));
    }

    @Transactional(readOnly = true)
    public ParametreFacturation consulter(UUID logementId, UUID utilisateurId) {
        logements.verifierGestion(logementId, utilisateurId);
        return de(logementId);
    }

    @Transactional
    public ParametreFacturation modifier(UUID logementId, UUID utilisateurId, Delais d) {
        logements.verifierGestion(logementId, utilisateurId);
        if (!logements.estBailleur(logementId, utilisateurId)) {
            throw new AccesRefuseException("Seul le bailleur modifie les délais de facturation");
        }
        ParametreFacturation p = parametres.findById(logementId).orElse(null);
        if (p == null) {
            return parametres.save(new ParametreFacturation(logementId, d.joursEmissionAvant(), d.joursRappelAvant(),
                    d.rappelJourMeme(), d.joursPremiereRelance(), d.intervalleRelance()));
        }
        p.modifier(d.joursEmissionAvant(), d.joursRappelAvant(), d.rappelJourMeme(), d.joursPremiereRelance(),
                d.intervalleRelance());
        return p;
    }
}
