package com.gilo.logements.entite;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Logement qui a déjà une facture ou un paiement (événements FactureEmise et PaiementEnregistre
 * du service Facturation) : il ne peut plus être supprimé, seulement désactivé (RG-2).
 */
@Entity
@Table(name = "logement_facture")
public class LogementFacture {

    @Id
    private UUID logementId;

    @Column(nullable = false)
    private Instant depuis;

    protected LogementFacture() {
    }

    public LogementFacture(UUID logementId, Instant depuis) {
        this.logementId = logementId;
        this.depuis = depuis;
    }
}
