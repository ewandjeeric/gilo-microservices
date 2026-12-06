package com.gilo.facturation.entite;

import java.time.LocalDate;

/** Cycle de vie d'une facture (figure 19 du dossier d'analyse). */
public enum StatutFacture {
    EMISE, PARTIELLEMENT_PAYEE, EN_RETARD, PAYEE, ANNULEE;

    /**
     * Calcule le statut à partir des montants et de la date. Règle pure, sans dépendance.
     *
     * @param joursAvantRetard nombre de jours après l'échéance à partir duquel un reste dû met la facture en retard
     */
    public static StatutFacture calculer(long montantDu, long montantPaye, LocalDate dateEcheance,
                                         int joursAvantRetard, LocalDate aujourdhui, boolean annulee) {
        if (annulee) {
            return ANNULEE;
        }
        if (montantPaye >= montantDu) {
            return PAYEE;
        }
        if (!aujourdhui.isBefore(dateEcheance.plusDays(joursAvantRetard))) {
            return EN_RETARD;
        }
        return montantPaye > 0 ? PARTIELLEMENT_PAYEE : EMISE;
    }

    public boolean ouverte() {
        return this == EMISE || this == PARTIELLEMENT_PAYEE || this == EN_RETARD;
    }
}
