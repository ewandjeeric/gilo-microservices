package com.gilo.facturation.service;

import java.util.UUID;

/** Vue d'un logement tirée de la copie locale (événements du service Logements). */
public record LogementResume(UUID id, UUID bailleurId, String nom, String ville, String quartier, long loyer,
                             String periodicite, int moisParPeriode, int jourEcheance, boolean occupe,
                             boolean actif) {
}
