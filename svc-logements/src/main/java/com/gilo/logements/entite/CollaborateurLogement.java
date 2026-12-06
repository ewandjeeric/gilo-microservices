package com.gilo.logements.entite;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Copie locale des collaborations (service Utilisateurs) : un collaborateur actif sur un logement.
 * Remplacée à chaque événement CollaborationActivee, supprimée par CollaborationRetiree.
 */
@Entity
@Table(name = "collaborateur_logement")
public class CollaborateurLogement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID collaborationId;

    @Column(nullable = false)
    private UUID logementId;

    @Column(nullable = false)
    private UUID collaborateurId;

    @Column(nullable = false)
    private UUID bailleurId;

    protected CollaborateurLogement() {
    }

    public CollaborateurLogement(UUID collaborationId, UUID logementId, UUID collaborateurId, UUID bailleurId) {
        this.collaborationId = collaborationId;
        this.logementId = logementId;
        this.collaborateurId = collaborateurId;
        this.bailleurId = bailleurId;
    }

    public UUID getLogementId() { return logementId; }
    public UUID getCollaborateurId() { return collaborateurId; }
    public UUID getBailleurId() { return bailleurId; }
}
