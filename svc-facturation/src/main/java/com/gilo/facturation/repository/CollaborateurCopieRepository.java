package com.gilo.facturation.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.gilo.facturation.entite.CollaborateurCopie;

public interface CollaborateurCopieRepository extends JpaRepository<CollaborateurCopie, UUID> {

    boolean existsByCollaborateurIdAndLogementId(UUID collaborateurId, UUID logementId);

    List<CollaborateurCopie> findByLogementId(UUID logementId);

    @Modifying
    @Query("delete from CollaborateurCopie c where c.collaborationId = :collaborationId")
    int supprimerCollaboration(UUID collaborationId);

    @Modifying
    @Query("delete from CollaborateurCopie c where c.logementId = :logementId")
    int supprimerLogement(UUID logementId);
}
