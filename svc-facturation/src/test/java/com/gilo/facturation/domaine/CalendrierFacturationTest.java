package com.gilo.facturation.domaine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;

class CalendrierFacturationTest {

    private static final Cadence MOIS = Cadence.MENSUELLE;
    private static final Cadence TRIMESTRE = Cadence.de("TRIMESTRIELLE", 3);
    private static final Cadence SEMAINE = Cadence.de("HEBDOMADAIRE", 0);
    private static final Cadence JOUR = Cadence.de("JOURNALIERE", 0);

    private static LocalDate d(int a, int m, int j) {
        return LocalDate.of(a, m, j);
    }

    @Test
    void echeanceRameneeAuDernierJourDuMois() {
        assertEquals(d(2027, 2, 28), CalendrierFacturation.echeance(d(2027, 2, 1), MOIS, 31));
        assertEquals(d(2028, 2, 29), CalendrierFacturation.echeance(d(2028, 2, 1), MOIS, 30));
        assertEquals(d(2026, 12, 5), CalendrierFacturation.echeance(d(2026, 12, 1), MOIS, 5));
    }

    @Test
    void factureEmiseSeptJoursAvantLEcheance() {
        // Échéance le 5 janvier : émission le 29 décembre
        LocalDate janvier = d(2027, 1, 1);
        assertTrue(CalendrierFacturation.periodesAEmettre(janvier, MOIS, 5, 7, d(2026, 12, 28)).isEmpty());
        assertEquals(List.of(janvier), CalendrierFacturation.periodesAEmettre(janvier, MOIS, 5, 7, d(2026, 12, 29)));
    }

    @Test
    void rattrapageDesPeriodesManquees() {
        List<LocalDate> p = CalendrierFacturation.periodesAEmettre(d(2026, 9, 1), MOIS, 5, 7, d(2026, 11, 30));
        assertEquals(List.of(d(2026, 9, 1), d(2026, 10, 1), d(2026, 11, 1), d(2026, 12, 1)), p);
    }

    @Test
    void periodiciteTrimestrielle() {
        List<LocalDate> p = CalendrierFacturation.periodesAEmettre(d(2026, 1, 1), TRIMESTRE, 1, 7, d(2026, 6, 30));
        assertEquals(List.of(d(2026, 1, 1), d(2026, 4, 1), d(2026, 7, 1)), p);
    }

    @Test
    void periodiciteHebdomadaire() {
        // Location commencée le mercredi 9 décembre : semaines du 9, du 16 et du 23 ; échéance le premier jour,
        // émission au plus 6 jours avant (le 17 décembre, la semaine du 23 est donc émise).
        List<LocalDate> p = CalendrierFacturation.periodesAEmettre(d(2026, 12, 9), SEMAINE, 5, 7, d(2026, 12, 17));
        assertEquals(List.of(d(2026, 12, 9), d(2026, 12, 16), d(2026, 12, 23)), p);
        assertEquals(d(2026, 12, 16), CalendrierFacturation.echeance(d(2026, 12, 16), SEMAINE, 5));
    }

    @Test
    void periodiciteJournaliere() {
        // Une facture par jour, émise le jour même, jamais par avance
        List<LocalDate> p = CalendrierFacturation.periodesAEmettre(d(2026, 12, 9), JOUR, 5, 7, d(2026, 12, 11));
        assertEquals(List.of(d(2026, 12, 9), d(2026, 12, 10), d(2026, 12, 11)), p);
    }

    @Test
    void rattrapagePlafonne() {
        assertEquals(CalendrierFacturation.RATTRAPAGE_MAX, CalendrierFacturation.periodesAEmettre(
                d(2000, 1, 1), MOIS, 1, 7, d(2026, 1, 1)).size());
    }

    @Test
    void libelles() {
        assertEquals("novembre 2026", CalendrierFacturation.libelle(d(2026, 11, 1), MOIS, Locale.FRENCH));
        assertEquals("novembre 2026 – janvier 2027", CalendrierFacturation.libelle(d(2026, 11, 1), TRIMESTRE, Locale.FRENCH));
        assertEquals("9 – 15 décembre 2026", CalendrierFacturation.libelle(d(2026, 12, 9), SEMAINE, Locale.FRENCH));
        assertEquals("28 décembre 2026 – 3 janvier 2027", CalendrierFacturation.libelle(d(2026, 12, 28), SEMAINE, Locale.FRENCH));
        assertEquals("27 novembre – 3 décembre 2026", CalendrierFacturation.libelle(d(2026, 11, 27), SEMAINE, Locale.FRENCH));
        assertEquals("9 décembre 2026", CalendrierFacturation.libelle(d(2026, 12, 9), JOUR, Locale.FRENCH));
    }
}
