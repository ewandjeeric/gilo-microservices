package com.gilo.logements.entite;

/**
 * Périodicité de paiement du loyer. Les périodicités hebdomadaire et journalière ne se comptent pas en mois
 * (0) : le service Facturation les découpe en périodes de 7 jours ou d'un jour à partir du début de la location.
 */
public enum Periodicite {
    MENSUELLE(1), TRIMESTRIELLE(3), SEMESTRIELLE(6), ANNUELLE(12), HEBDOMADAIRE(0), JOURNALIERE(0);

    private final int mois;

    Periodicite(int mois) {
        this.mois = mois;
    }

    public int mois() {
        return mois;
    }
}
