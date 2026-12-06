package com.gilo.facturation.domaine;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import com.gilo.commun.evenements.contrats.AlerteFacture;

/**
 * Calendrier des alertes (RG-11) : rappel J-3, rappel le jour même, relance à J+3 puis tous les
 * 7 jours tant qu'un reste à payer subsiste. Aucune alerte pour une facture soldée.
 */
public final class PolitiqueAlertes {

    public record Parametres(int joursRappelAvant, boolean rappelJourMeme, int joursPremiereRelance,
                             int intervalleRelance) {
    }

    private PolitiqueAlertes() {
    }

    public static Optional<AlerteFacture.Type> alerteDuJour(LocalDate dateEcheance, long resteAPayer,
                                                            LocalDate aujourdhui, Parametres p) {
        if (resteAPayer <= 0) {
            return Optional.empty();
        }
        long ecart = ChronoUnit.DAYS.between(dateEcheance, aujourdhui); // négatif avant l'échéance
        if (p.joursRappelAvant() > 0 && ecart == -p.joursRappelAvant()) {
            return Optional.of(AlerteFacture.Type.RAPPEL_AVANT);
        }
        if (ecart == 0 && p.rappelJourMeme()) {
            return Optional.of(AlerteFacture.Type.ECHEANCE_JOUR);
        }
        if (ecart >= p.joursPremiereRelance()) {
            long depuisPremiere = ecart - p.joursPremiereRelance();
            if (p.intervalleRelance() <= 0 ? depuisPremiere == 0 : depuisPremiere % p.intervalleRelance() == 0) {
                return Optional.of(AlerteFacture.Type.RELANCE);
            }
        }
        return Optional.empty();
    }
}
