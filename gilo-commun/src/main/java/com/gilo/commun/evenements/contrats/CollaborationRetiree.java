package com.gilo.commun.evenements.contrats;

import java.util.UUID;

/** Collaboration retirée : le collaborateur perd l'accès à tous les logements qu'elle confiait. */
public record CollaborationRetiree(UUID collaborationId, UUID bailleurId, UUID collaborateurId) {
}
