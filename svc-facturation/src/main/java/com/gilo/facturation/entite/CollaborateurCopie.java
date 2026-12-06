package com.gilo.facturation.entite;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Copie locale : collaborateur actif sur un logement (CollaborationActivee, CollaborationRetiree). */
@Entity
@Table(name = "collaborateur_copie")
public class CollaborateurCopie {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID collaborationId;

    @Column(nullable = false)
    private UUID logementId;

    @Column(nullable = false)
    private UUID collaborateurId;

    protected CollaborateurCopie() {
    }

    public CollaborateurCopie(UUID collaborationId, UUID logementId, UUID collaborateurId) {
        this.collaborationId = collaborationId;
        this.logementId = logementId;
        this.collaborateurId = collaborateurId;
    }

    public UUID getCollaborateurId() { return collaborateurId; }
}
