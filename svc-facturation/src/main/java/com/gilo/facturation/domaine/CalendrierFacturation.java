package com.gilo.facturation.domaine;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Calcul des périodes de loyer et de leurs dates d'échéance. Règles pures, sans dépendance au
 * framework, testées unitairement. Une période est identifiée par son premier jour.
 */
public final class CalendrierFacturation {

    /** Garde-fou contre un rattrapage infini (ex. location saisie avec un début très ancien). */
    public static final int RATTRAPAGE_MAX = 36;

    private CalendrierFacturation() {
    }

    /**
     * Date d'échéance d'une période. En mois : le jour choisi, ramené au dernier jour pour les mois courts.
     * En jours (hebdomadaire, journalière) : le loyer est dû le premier jour de la période.
     */
    public static LocalDate echeance(LocalDate debutPeriode, Cadence cadence, int jourEcheance) {
        if (cadence.enJours()) {
            return debutPeriode;
        }
        YearMonth m = YearMonth.from(debutPeriode);
        return m.atDay(Math.min(jourEcheance, m.lengthOfMonth()));
    }

    /** Date à partir de laquelle la facture d'une période doit être émise. */
    public static LocalDate dateEmission(LocalDate debutPeriode, Cadence cadence, int jourEcheance, int joursAvant) {
        return echeance(debutPeriode, cadence, jourEcheance).minusDays(cadence.joursEmissionAvant(joursAvant));
    }

    /**
     * Périodes dont la facture doit être émise aujourd'hui : à partir de la première période non
     * encore facturée, tant que leur date d'émission est atteinte.
     *
     * @param premiereNonFacturee premier jour de la première période sans facture
     */
    public static List<LocalDate> periodesAEmettre(LocalDate premiereNonFacturee, Cadence cadence, int jourEcheance,
                                                   int joursAvant, LocalDate aujourdhui) {
        List<LocalDate> resultat = new ArrayList<>();
        LocalDate p = premiereNonFacturee;
        while (!aujourdhui.isBefore(dateEmission(p, cadence, jourEcheance, joursAvant))
                && resultat.size() < RATTRAPAGE_MAX) {
            resultat.add(p);
            p = cadence.periodeSuivante(p);
        }
        return resultat;
    }

    /**
     * Libellé lisible : « novembre 2026 », « novembre 2026 – janvier 2027 » (en mois),
     * « 9 – 15 décembre 2026 », « 30 décembre 2026 – 5 janvier 2027 » (semaine) ou « 9 décembre 2026 » (jour).
     */
    public static String libelle(LocalDate debutPeriode, Cadence cadence, Locale langue) {
        if (cadence.enJours()) {
            LocalDate fin = cadence.finPeriode(debutPeriode);
            if (fin.equals(debutPeriode)) {
                return jour(debutPeriode, langue);
            }
            String debut = debutPeriode.getYear() != fin.getYear() ? jour(debutPeriode, langue)
                    : debutPeriode.getMonth() != fin.getMonth()
                    ? debutPeriode.getDayOfMonth() + " " + nomMois(debutPeriode, langue)
                    : String.valueOf(debutPeriode.getDayOfMonth());
            return debut + " – " + jour(fin, langue);
        }
        YearMonth m = YearMonth.from(debutPeriode);
        String debut = mois(m, langue);
        if (cadence.mois() <= 1) {
            return debut;
        }
        return debut + " – " + mois(m.plusMonths(cadence.mois() - 1L), langue);
    }

    private static String jour(LocalDate d, Locale langue) {
        return d.getDayOfMonth() + " " + nomMois(d, langue) + " " + d.getYear();
    }

    private static String nomMois(LocalDate d, Locale langue) {
        return d.getMonth().getDisplayName(TextStyle.FULL_STANDALONE, langue);
    }

    private static String mois(YearMonth m, Locale langue) {
        return m.getMonth().getDisplayName(TextStyle.FULL_STANDALONE, langue) + " " + m.getYear();
    }
}
