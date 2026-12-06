package com.gilo.commun.evenements.contrats;

import java.util.Set;
import java.util.UUID;

/**
 * Collaboration active, avec la liste complète des logements confiés (à l'acceptation ou après
 * modification des droits). Les consommateurs remplacent leurs lignes pour cette collaboration.
 */
public record CollaborationActivee(UUID collaborationId, UUID bailleurId, UUID collaborateurId,
                                   Set<UUID> logements) {
}
