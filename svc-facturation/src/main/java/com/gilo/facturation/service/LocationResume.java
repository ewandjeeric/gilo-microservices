package com.gilo.facturation.service;

import java.time.LocalDate;
import java.util.UUID;

/** Vue d'une location tirée de la copie locale ; locataireId vide pour un occupant non inscrit. */
public record LocationResume(UUID id, UUID logementId, UUID locataireId, String nomOccupant,
                             String telephoneOccupant, LocalDate debut, LocalDate fin, boolean active) {

    /** Nom porté sur les factures. */
    public String destinataire() {
        return nomOccupant;
    }
}
