package com.gilo.commun.evenements.contrats;

import java.util.UUID;

/** Logement supprimé (possible seulement sans facture ni paiement). */
public record LogementSupprime(UUID logementId, UUID bailleurId) {
}
