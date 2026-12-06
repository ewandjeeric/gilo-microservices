package com.gilo.logements.repository;

import com.gilo.logements.entite.Location;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LocationRepository extends JpaRepository<Location, UUID> {

    Optional<Location> findByLogementIdAndStatut(UUID logementId, Location.Statut statut);

    List<Location> findByLocataireIdOrderByDebutDesc(UUID locataireId);

    List<Location> findByLogementIdOrderByDebutDesc(UUID logementId);
}
