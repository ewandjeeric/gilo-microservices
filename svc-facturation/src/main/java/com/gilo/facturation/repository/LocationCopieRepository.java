package com.gilo.facturation.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gilo.facturation.entite.LocationCopie;

public interface LocationCopieRepository extends JpaRepository<LocationCopie, UUID> {

    Optional<LocationCopie> findFirstByLogementIdAndFinIsNull(UUID logementId);

    List<LocationCopie> findByLocataireId(UUID locataireId);
}
