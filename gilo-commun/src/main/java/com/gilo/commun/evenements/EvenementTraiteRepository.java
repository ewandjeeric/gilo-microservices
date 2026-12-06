package com.gilo.commun.evenements;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface EvenementTraiteRepository extends JpaRepository<EvenementTraite, UUID> {

    @Modifying
    @Query("delete from EvenementTraite e where e.traiteLe < :avant")
    int purgerAvant(Instant avant);
}
