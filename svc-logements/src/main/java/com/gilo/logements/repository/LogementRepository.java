package com.gilo.logements.repository;

import com.gilo.logements.entite.Logement;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LogementRepository extends JpaRepository<Logement, UUID> {

    List<Logement> findByBailleurIdOrderByCreeLeDesc(UUID bailleurId);

    List<Logement> findByIdInOrderByCreeLeDesc(Collection<UUID> ids);

    Optional<Logement> findByJetonPartage(String jeton);

    List<Logement> findByActifTrueAndOccupation(Logement.Occupation occupation);
}
