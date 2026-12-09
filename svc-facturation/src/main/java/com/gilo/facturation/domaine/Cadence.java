package com.gilo.facturation.domaine;

import java.time.LocalDate;

/**
 * Durée d'une période de loyer : en mois (mensuelle, trimestrielle, semestrielle, annuelle) ou en jours
 * (hebdomadaire, journalière). Une période en mois commence le 1er du mois ; une période en jours commence
 * le jour du début de la location, puis s'enchaîne sans trou.
 */
public record Cadence(int mois, int jours) {

    public static final Cadence MENSUELLE = new Cadence(1, 0);

    public Cadence {
        if (mois < 0 || jours < 0 || (mois == 0) == (jours == 0)) {
            throw new IllegalArgumentException("Cadence invalide : " + mois + " mois, " + jours + " jours");
        }
    }

    /** Cadence d'un logement, d'après sa périodicité (nom de l'énumération du service Logements). */
    public static Cadence de(String periodicite, int moisParPeriode) {
        return switch (periodicite == null ? "" : periodicite) {
            case "HEBDOMADAIRE" -> new Cadence(0, 7);
            case "JOURNALIERE" -> new Cadence(0, 1);
            default -> new Cadence(Math.max(1, moisParPeriode), 0);
        };
    }

    /** Cadence d'une facture déjà émise (colonnes mois_par_periode et jours_par_periode). */
    public static Cadence enregistree(int moisParPeriode, int joursParPeriode) {
        return joursParPeriode > 0 ? new Cadence(0, joursParPeriode) : new Cadence(Math.max(1, moisParPeriode), 0);
    }

    public boolean enJours() {
        return jours > 0;
    }

    /** Premier jour de la période contenant cette date (1er du mois pour une cadence en mois). */
    public LocalDate debutPeriode(LocalDate date) {
        return enJours() ? date : date.withDayOfMonth(1);
    }

    public LocalDate periodeSuivante(LocalDate debut) {
        return enJours() ? debut.plusDays(jours) : debut.plusMonths(mois);
    }

    /** Dernier jour couvert par la période. */
    public LocalDate finPeriode(LocalDate debut) {
        return periodeSuivante(debut).minusDays(1);
    }

    /**
     * Délai d'émission avant l'échéance. Pour une cadence en jours, il est plafonné à la durée de la période
     * moins un jour : sinon une location journalière recevrait d'un coup une semaine de factures d'avance.
     */
    public int joursEmissionAvant(int parametre) {
        return enJours() ? Math.min(parametre, jours - 1) : parametre;
    }
}
