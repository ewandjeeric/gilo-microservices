package com.gilo.facturation.domaine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.gilo.facturation.domaine.Imputation.FactureOuverte;

class ImputationTest {

    private final UUID octobre = UUID.randomUUID();
    private final UUID novembre = UUID.randomUUID();

    @Test
    void paiementPartielSurLaPlusAncienne() {
        var r = Imputation.repartir(60_000, List.of(new FactureOuverte(octobre, 100_000), new FactureOuverte(novembre, 100_000)));
        assertEquals(1, r.affectations().size());
        assertEquals(60_000, r.affectations().get(0).montant());
        assertFalse(r.affectations().get(0).soldee());
        assertEquals(0, r.excedent());
    }

    @Test
    void soldeEtCompleteLaSuivante() {
        var r = Imputation.repartir(140_000, List.of(new FactureOuverte(octobre, 40_000), new FactureOuverte(novembre, 100_000)));
        assertEquals(2, r.affectations().size());
        assertTrue(r.affectations().get(0).soldee());
        assertTrue(r.affectations().get(1).soldee());
        assertEquals(0, r.excedent());
    }

    @Test
    void excedentPourLesFacturesDAvance() {
        var r = Imputation.repartir(350_000, List.of(new FactureOuverte(octobre, 100_000)));
        assertEquals(250_000, r.excedent());
    }

    @Test
    void paiementSansFactureOuverte() {
        var r = Imputation.repartir(100_000, List.of());
        assertTrue(r.affectations().isEmpty());
        assertEquals(100_000, r.excedent());
    }

    @Test
    void montantInvalide() {
        assertThrows(IllegalArgumentException.class, () -> Imputation.repartir(0, List.of()));
    }
}
