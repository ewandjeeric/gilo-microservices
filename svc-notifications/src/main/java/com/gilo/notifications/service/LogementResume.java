package com.gilo.notifications.service;

import java.util.UUID;

/** Nom, bailleur et devise (code ISO 4217, null = FCFA) d'un logement, tirés de la copie locale. */
public record LogementResume(UUID id, UUID bailleurId, String nom, String devise) {
}
