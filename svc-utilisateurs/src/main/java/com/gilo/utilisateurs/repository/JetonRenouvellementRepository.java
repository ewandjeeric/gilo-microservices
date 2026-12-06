package com.gilo.utilisateurs.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.gilo.utilisateurs.entite.JetonRenouvellement;

public interface JetonRenouvellementRepository extends JpaRepository<JetonRenouvellement, UUID> {

    Optional<JetonRenouvellement> findByEmpreinte(String empreinte);

    List<JetonRenouvellement> findByFamille(UUID famille);

    @Query("select j from JetonRenouvellement j where j.utilisateurId = :utilisateurId and j.revoqueLe is null and j.remplaceLe is null")
    List<JetonRenouvellement> actifs(UUID utilisateurId);

    @Modifying
    @Query("delete from JetonRenouvellement j where j.expireLe < :avant")
    int supprimerExpires(Instant avant);
}
