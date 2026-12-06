package com.gilo.notifications.repository;

import com.gilo.notifications.entite.Appareil;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AppareilRepository extends JpaRepository<Appareil, UUID> {

    List<Appareil> findByUtilisateurId(UUID utilisateurId);

    Optional<Appareil> findByJetonPush(String jetonPush);
}
