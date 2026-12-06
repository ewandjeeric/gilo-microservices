package com.gilo.logements.repository;

import com.gilo.logements.entite.PhotoLogement;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PhotoLogementRepository extends JpaRepository<PhotoLogement, UUID> {

    List<PhotoLogement> findByLogementIdOrderByOrdre(UUID logementId);

    long countByLogementId(UUID logementId);
}
