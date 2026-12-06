package com.gilo.logements.entite;

/** Périodicité de paiement du loyer. */
public enum Periodicite {
    MENSUELLE(1), TRIMESTRIELLE(3), SEMESTRIELLE(6), ANNUELLE(12);

    private final int mois;

    Periodicite(int mois) {
        this.mois = mois;
    }

    public int mois() {
        return mois;
    }
}
