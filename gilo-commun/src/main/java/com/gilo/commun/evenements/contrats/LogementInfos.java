package com.gilo.commun.evenements.contrats;

import java.util.UUID;

/**
 * État d'un logement utile aux autres services. Porté par LogementCree et LogementModifie (publié
 * aussi à la désactivation et à la réactivation, avec actif à jour). devise : code ISO 4217 du loyer (XAF par
 * défaut ; absent des événements publiés avant son ajout).
 */
public record LogementInfos(UUID logementId, UUID bailleurId, String nom, String ville, String quartier,
                            long loyer, String periodicite, int moisParPeriode, int jourEcheance, boolean actif,
                            boolean occupe, String devise) {
}
