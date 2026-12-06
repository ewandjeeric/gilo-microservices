package com.gilo.notifications.entite;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Copie locale du nom et du bailleur d'un logement, cités dans les messages. */
@Entity
@Table(name = "logement_copie")
public class LogementCopie {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID bailleurId;

    private String nom;

    protected LogementCopie() {
    }

    public LogementCopie(UUID id) {
        this.id = id;
    }

    public void mettreAJour(UUID bailleurId, String nom) {
        this.bailleurId = bailleurId;
        this.nom = nom;
    }

    public UUID getId() { return id; }
    public UUID getBailleurId() { return bailleurId; }
    public String getNom() { return nom; }
}
