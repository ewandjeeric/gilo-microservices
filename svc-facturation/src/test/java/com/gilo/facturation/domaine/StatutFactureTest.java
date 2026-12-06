package com.gilo.facturation.domaine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.gilo.facturation.entite.StatutFacture;

class StatutFactureTest {

    private static final LocalDate ECHEANCE = LocalDate.of(2026, 12, 5);

    private StatutFacture statut(long paye, LocalDate jour) {
        return StatutFacture.calculer(100_000, paye, ECHEANCE, 1, jour, false);
    }

    @Test
    void cycleDeVie() {
        assertEquals(StatutFacture.EMISE, statut(0, ECHEANCE.minusDays(7)));
        assertEquals(StatutFacture.PARTIELLEMENT_PAYEE, statut(40_000, ECHEANCE));
        assertEquals(StatutFacture.EN_RETARD, statut(40_000, ECHEANCE.plusDays(1)));
        assertEquals(StatutFacture.EN_RETARD, statut(0, ECHEANCE.plusDays(1)));
        assertEquals(StatutFacture.PAYEE, statut(100_000, ECHEANCE.plusDays(10)));
        assertEquals(StatutFacture.ANNULEE, StatutFacture.calculer(100_000, 0, ECHEANCE, 1, ECHEANCE, true));
    }
}
