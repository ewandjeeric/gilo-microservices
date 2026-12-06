package com.gilo.utilisateurs.repository;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.gilo.utilisateurs.entite.DefiMfa;

public interface DefiMfaRepository extends JpaRepository<DefiMfa, UUID> {

    @Modifying
    @Query("delete from DefiMfa d where d.expireLe < :avant")
    int supprimerExpires(Instant avant);
}
