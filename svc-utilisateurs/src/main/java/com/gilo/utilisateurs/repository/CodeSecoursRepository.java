package com.gilo.utilisateurs.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.gilo.utilisateurs.entite.CodeSecours;

public interface CodeSecoursRepository extends JpaRepository<CodeSecours, UUID> {

    List<CodeSecours> findByUtilisateurIdAndUtiliseLeIsNull(UUID utilisateurId);

    @Modifying
    @Query("delete from CodeSecours c where c.utilisateurId = :utilisateurId")
    int supprimerPourUtilisateur(UUID utilisateurId);
}
