package com.gilo.commun.evenements.contrats;

import java.time.LocalDate;
import java.util.UUID;

/** Occupant associé à un logement ; locataireId est vide pour un occupant non inscrit sur GILO. */
public record LocationDemarree(UUID locationId, UUID logementId, UUID locataireId, String nomOccupant,
                               String telephoneOccupant, LocalDate debut) {
}
