package com.gilo.facturation.domaine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;

class CalendrierFacturationTest {

    @Test
    void echeanceRameneeAuDernierJourDuMois() {
        assertEquals(LocalDate.of(2027, 2, 28), CalendrierFacturation.echeance(YearMonth.of(2027, 2), 31));
        assertEquals(LocalDate.of(2028, 2, 29), CalendrierFacturation.echeance(YearMonth.of(2028, 2), 30));
        assertEquals(LocalDate.of(2026, 12, 5), CalendrierFacturation.echeance(YearMonth.of(2026, 12), 5));
    }

    @Test
    void factureEmiseSeptJoursAvantLEcheance() {
        // Échéance le 5 janvier : émission le 29 décembre
        YearMonth janvier = YearMonth.of(2027, 1);
        assertTrue(CalendrierFacturation.periodesAEmettre(janvier, 1, 5, 7, LocalDate.of(2026, 12, 28)).isEmpty());
        assertEquals(List.of(janvier),
                CalendrierFacturation.periodesAEmettre(janvier, 1, 5, 7, LocalDate.of(2026, 12, 29)));
    }

    @Test
    void rattrapageDesPeriodesManquees() {
        List<YearMonth> p = CalendrierFacturation.periodesAEmettre(YearMonth.of(2026, 9), 1, 5, 7,
                LocalDate.of(2026, 11, 30));
        assertEquals(List.of(YearMonth.of(2026, 9), YearMonth.of(2026, 10), YearMonth.of(2026, 11), YearMonth.of(2026, 12)), p);
    }

    @Test
    void periodiciteTrimestrielle() {
        List<YearMonth> p = CalendrierFacturation.periodesAEmettre(YearMonth.of(2026, 1), 3, 1, 7,
                LocalDate.of(2026, 6, 30));
        assertEquals(List.of(YearMonth.of(2026, 1), YearMonth.of(2026, 4), YearMonth.of(2026, 7)), p);
    }

    @Test
    void rattrapagePlafonne() {
        assertEquals(CalendrierFacturation.RATTRAPAGE_MAX, CalendrierFacturation.periodesAEmettre(
                YearMonth.of(2000, 1), 1, 1, 7, LocalDate.of(2026, 1, 1)).size());
    }

    @Test
    void libelles() {
        assertEquals("novembre 2026", CalendrierFacturation.libelle(YearMonth.of(2026, 11), 1, Locale.FRENCH));
        assertEquals("novembre 2026 – janvier 2027",
                CalendrierFacturation.libelle(YearMonth.of(2026, 11), 3, Locale.FRENCH));
    }
}
