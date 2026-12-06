package com.gilo.logements.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.gilo.logements.entite.CollaborateurLogement;

public interface CollaborateurLogementRepository extends JpaRepository<CollaborateurLogement, UUID> {

    boolean existsByCollaborateurIdAndLogementIdAndBailleurId(UUID collaborateurId, UUID logementId, UUID bailleurId);

    List<CollaborateurLogement> findByCollaborateurId(UUID collaborateurId);

    @Modifying
    @Query("delete from CollaborateurLogement c where c.collaborationId = :collaborationId")
    int supprimerCollaboration(UUID collaborationId);

    @Modifying
    @Query("delete from CollaborateurLogement c where c.logementId = :logementId")
    int supprimerLogement(UUID logementId);
}
