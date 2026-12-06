package com.gilo.facturation.repository;

import com.gilo.facturation.entite.Paiement;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PaiementRepository extends JpaRepository<Paiement, UUID> {

    List<Paiement> findByLogementIdOrderByEnregistreLeDesc(UUID logementId);

    List<Paiement> findByLocationIdInOrderByEnregistreLeDesc(Collection<UUID> locationIds);

    boolean existsByLogementId(UUID logementId);
}
