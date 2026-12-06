package com.gilo.facturation.domaine;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Calcul des périodes de loyer et de leurs dates d'échéance. Règles pures, sans dépendance au
 * framework, testées unitairement.
 */
public final class CalendrierFacturation {

    /** Garde-fou contre un rattrapage infini (ex. location saisie avec un début très ancien). */
    public static final int RATTRAPAGE_MAX = 36;

    private CalendrierFacturation() {
    }

    /** Date d'échéance d'une période : le jour choisi, ramené au dernier jour pour les mois courts. */
    public static LocalDate echeance(YearMonth debutPeriode, int jourEcheance) {
        return debutPeriode.atDay(Math.min(jourEcheance, debutPeriode.lengthOfMonth()));
    }

    public static YearMonth periodeSuivante(YearMonth debutPeriode, int moisParPeriode) {
        return debutPeriode.plusMonths(moisParPeriode);
    }

    /** Date à partir de laquelle la facture d'une période doit être émise. */
    public static LocalDate dateEmission(YearMonth debutPeriode, int jourEcheance, int joursAvant) {
        return echeance(debutPeriode, jourEcheance).minusDays(joursAvant);
    }

    /**
     * Périodes dont la facture doit être émise aujourd'hui : à partir de la première période non
     * encore facturée, tant que leur date d'émission est atteinte.
     *
     * @param premiereNonFacturee première période sans facture (mois de début de la location, ou période suivant la dernière facture)
     */
    public static List<YearMonth> periodesAEmettre(YearMonth premiereNonFacturee, int moisParPeriode, int jourEcheance,
                                                   int joursAvant, LocalDate aujourdhui) {
        List<YearMonth> resultat = new ArrayList<>();
        YearMonth p = premiereNonFacturee;
        while (!aujourdhui.isBefore(dateEmission(p, jourEcheance, joursAvant)) && resultat.size() < RATTRAPAGE_MAX) {
            resultat.add(p);
            p = periodeSuivante(p, moisParPeriode);
        }
        return resultat;
    }

    /** Libellé lisible : « novembre 2026 » ou « novembre 2026 – janvier 2027 ». */
    public static String libelle(YearMonth debutPeriode, int moisParPeriode, Locale langue) {
        String debut = mois(debutPeriode, langue);
        if (moisParPeriode <= 1) {
            return debut;
        }
        return debut + " – " + mois(debutPeriode.plusMonths(moisParPeriode - 1L), langue);
    }

    private static String mois(YearMonth m, Locale langue) {
        return m.getMonth().getDisplayName(TextStyle.FULL_STANDALONE, langue) + " " + m.getYear();
    }
}
