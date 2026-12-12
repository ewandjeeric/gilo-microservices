package com.gilo.utilisateurs.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gilo.utilisateurs.entite.Utilisateur;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, UUID> {

    Optional<Utilisateur> findByTelephone(String telephone);

    Optional<Utilisateur> findByEmail(String email);

    /** Comptes dont le numéro (au format international) se termine par ces chiffres : numéro saisi sans indicatif. */
    List<Utilisateur> findByTelephoneEndingWith(String chiffres);

    List<Utilisateur> findByStatutAndCreeLeBefore(Utilisateur.Statut statut, Instant avant);
}
