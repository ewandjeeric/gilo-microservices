package com.gilo.notifications.entite;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Copie locale du nom, du bailleur et de la devise d'un logement, cités dans les messages. */
@Entity
@Table(name = "logement_copie")
public class LogementCopie {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID bailleurId;

    private String nom;

    /** Devise du loyer (code ISO 4217) ; null pour une copie antérieure à son ajout (FCFA). */
    private String devise;

    protected LogementCopie() {
    }

    public LogementCopie(UUID id) {
        this.id = id;
    }

    public void mettreAJour(UUID bailleurId, String nom, String devise) {
        if (devise != null) this.devise = devise;
        this.bailleurId = bailleurId;
        this.nom = nom;
    }

    public UUID getId() { return id; }
    public UUID getBailleurId() { return bailleurId; }
    public String getNom() { return nom; }
    public String getDevise() { return devise; }
}
