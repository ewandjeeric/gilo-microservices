package com.gilo.commun.evenements.contrats;

import java.time.LocalDate;
import java.util.UUID;

/** Fin de location, signalée par le locataire ou par un gestionnaire du logement. */
public record LocationTerminee(UUID locationId, UUID logementId, LocalDate fin, UUID auteurId,
                               boolean parLocataire) {
}
