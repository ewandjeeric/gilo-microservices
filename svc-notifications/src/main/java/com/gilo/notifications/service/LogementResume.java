package com.gilo.notifications.service;

import java.util.UUID;

/** Nom et bailleur d'un logement, tirés de la copie locale. */
public record LogementResume(UUID id, UUID bailleurId, String nom) {
}
