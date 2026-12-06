package com.gilo.logements.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gilo.logements.entite.UtilisateurConnu;

public interface UtilisateurConnuRepository extends JpaRepository<UtilisateurConnu, UUID> {

    Optional<UtilisateurConnu> findByTelephone(String telephone);

    Optional<UtilisateurConnu> findByEmail(String email);
}
