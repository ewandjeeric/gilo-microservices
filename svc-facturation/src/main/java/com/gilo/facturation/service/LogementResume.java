package com.gilo.facturation.service;

import java.util.UUID;

import com.gilo.facturation.domaine.Cadence;

/** Vue d'un logement tirée de la copie locale (événements du service Logements). */
public record LogementResume(UUID id, UUID bailleurId, String nom, String ville, String quartier, long loyer,
                             String periodicite, int moisParPeriode, int jourEcheance, boolean occupe,
                             boolean actif) {

    /** Durée d'une période de loyer de ce logement (en mois ou en jours selon la périodicité). */
    public Cadence cadence() {
        return Cadence.de(periodicite, moisParPeriode);
    }
}
