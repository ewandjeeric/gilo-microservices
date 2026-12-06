package com.gilo.facturation.entite;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.gilo.commun.erreur.RegleMetierException;
import com.gilo.facturation.domaine.PolitiqueAlertes;

/** Délais d'émission et d'alertes choisis par le bailleur pour un logement. */
@Entity
@Table(name = "parametre_facturation")
public class ParametreFacturation {

    @Id
    private UUID logementId;

    @Column(nullable = false)
    private int joursEmissionAvant;

    @Column(nullable = false)
    private int joursRappelAvant;

    @Column(nullable = false)
    private boolean rappelJourMeme;

    @Column(nullable = false)
    private int joursPremiereRelance;

    @Column(nullable = false)
    private int intervalleRelance;

    protected ParametreFacturation() {
    }

    public ParametreFacturation(UUID logementId, int joursEmissionAvant, int joursRappelAvant, boolean rappelJourMeme,
                         int joursPremiereRelance, int intervalleRelance) {
        this.logementId = logementId;
        modifier(joursEmissionAvant, joursRappelAvant, rappelJourMeme, joursPremiereRelance, intervalleRelance);
    }

    public void modifier(int joursEmissionAvant, int joursRappelAvant, boolean rappelJourMeme, int joursPremiereRelance,
                  int intervalleRelance) {
        if (joursEmissionAvant < 0 || joursEmissionAvant > 60 || joursRappelAvant < 0 || joursRappelAvant > 30
                || joursPremiereRelance < 1 || joursPremiereRelance > 30 || intervalleRelance < 1 || intervalleRelance > 60) {
            throw new RegleMetierException("Délais hors limites");
        }
        this.joursEmissionAvant = joursEmissionAvant;
        this.joursRappelAvant = joursRappelAvant;
        this.rappelJourMeme = rappelJourMeme;
        this.joursPremiereRelance = joursPremiereRelance;
        this.intervalleRelance = intervalleRelance;
    }

    public PolitiqueAlertes.Parametres alertes() {
        return new PolitiqueAlertes.Parametres(joursRappelAvant, rappelJourMeme, joursPremiereRelance, intervalleRelance);
    }

    public UUID getLogementId() { return logementId; }
    public int getJoursEmissionAvant() { return joursEmissionAvant; }
    public int getJoursRappelAvant() { return joursRappelAvant; }
    public boolean isRappelJourMeme() { return rappelJourMeme; }
    public int getJoursPremiereRelance() { return joursPremiereRelance; }
    public int getIntervalleRelance() { return intervalleRelance; }
}
