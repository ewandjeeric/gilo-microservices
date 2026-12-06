package com.gilo.commun.evenements.contrats;

import java.util.UUID;

/**
 * État d'un logement utile aux autres services. Porté par LogementCree et LogementModifie (publié
 * aussi à la désactivation et à la réactivation, avec actif à jour).
 */
public record LogementInfos(UUID logementId, UUID bailleurId, String nom, String ville, String quartier,
                            long loyer, String periodicite, int moisParPeriode, int jourEcheance, boolean actif,
                            boolean occupe) {
}
