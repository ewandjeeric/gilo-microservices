package com.gilo.utilisateurs.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.gilo.utilisateurs.entite.Collaboration;

public interface CollaborationRepository extends JpaRepository<Collaboration, UUID> {

    List<Collaboration> findByBailleurIdOrderByCreeLeDesc(UUID bailleurId);

    Optional<Collaboration> findByJeton(String jeton);

    List<Collaboration> findByCollaborateurIdAndStatut(UUID collaborateurId, Collaboration.Statut statut);

    @Query("select c from Collaboration c join c.logements l where l = :logementId")
    List<Collaboration> confiant(UUID logementId);
}
