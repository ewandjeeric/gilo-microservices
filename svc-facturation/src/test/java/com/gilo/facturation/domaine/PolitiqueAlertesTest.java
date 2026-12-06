package com.gilo.facturation.domaine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.gilo.commun.evenements.contrats.AlerteFacture.Type;

class PolitiqueAlertesTest {

    private static final PolitiqueAlertes.Parametres DEFAUT = new PolitiqueAlertes.Parametres(3, true, 3, 7);
    private static final LocalDate ECHEANCE = LocalDate.of(2026, 12, 5);

    private Optional<Type> le(int jour, int mois, long reste) {
        return PolitiqueAlertes.alerteDuJour(ECHEANCE, reste, LocalDate.of(mois == 12 ? 2026 : 2027, mois, jour), DEFAUT);
    }

    @Test
    void calendrierComplet() {
        assertEquals(Optional.of(Type.RAPPEL_AVANT), le(2, 12, 100_000));
        assertTrue(le(3, 12, 100_000).isEmpty());
        assertEquals(Optional.of(Type.ECHEANCE_JOUR), le(5, 12, 100_000));
        assertTrue(le(7, 12, 100_000).isEmpty());
        assertEquals(Optional.of(Type.RELANCE), le(8, 12, 100_000));
        assertTrue(le(9, 12, 100_000).isEmpty());
        assertEquals(Optional.of(Type.RELANCE), le(15, 12, 100_000));
        assertEquals(Optional.of(Type.RELANCE), le(22, 12, 100_000));
    }

    @Test
    void aucuneAlertePourUneFactureSoldee() {
        assertTrue(le(8, 12, 0).isEmpty());
        assertTrue(le(5, 12, 0).isEmpty());
    }

    @Test
    void rappelDuJourDesactivable() {
        var p = new PolitiqueAlertes.Parametres(3, false, 3, 7);
        assertTrue(PolitiqueAlertes.alerteDuJour(ECHEANCE, 1, ECHEANCE, p).isEmpty());
    }
}
