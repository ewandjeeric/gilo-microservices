package com.gilo.commun.evenements;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface EvenementSortantRepository extends JpaRepository<EvenementSortant, UUID> {

    /** Lot d'événements en attente ; « skip locked » laisse chaque exemplaire du service traiter un lot différent. */
    @Query(value = """
            select * from evenement_sortant where publie_le is null and tentatives < 20
            order by cree_le limit 100 for update skip locked
            """, nativeQuery = true)
    List<EvenementSortant> enAttente();

    @Modifying
    @Query("delete from EvenementSortant e where e.publieLe is not null and e.publieLe < :avant")
    int purgerPubliesAvant(Instant avant);
}
