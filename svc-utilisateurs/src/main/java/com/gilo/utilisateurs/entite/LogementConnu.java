package com.gilo.utilisateurs.entite;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Copie locale des logements (événements LogementCree et LogementModifie du service Logements) :
 * permet de vérifier, sans appel réseau, qu'un bailleur ne confie que ses propres logements.
 */
@Entity
@Table(name = "logement_connu")
public class LogementConnu {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID bailleurId;

    private String nom;

    @Column(nullable = false)
    private boolean actif;

    protected LogementConnu() {
    }

    public LogementConnu(UUID id, UUID bailleurId, String nom, boolean actif) {
        this.id = id;
        mettreAJour(bailleurId, nom, actif);
    }

    public void mettreAJour(UUID bailleurId, String nom, boolean actif) {
        this.bailleurId = bailleurId;
        this.nom = nom;
        this.actif = actif;
    }

    public UUID getId() { return id; }
    public UUID getBailleurId() { return bailleurId; }
    public String getNom() { return nom; }
    public boolean isActif() { return actif; }
}
