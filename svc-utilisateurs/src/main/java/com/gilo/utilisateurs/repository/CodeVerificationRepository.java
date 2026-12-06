package com.gilo.utilisateurs.repository;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.gilo.utilisateurs.entite.CodeVerification;

public interface CodeVerificationRepository extends JpaRepository<CodeVerification, UUID> {

    /** Nombre de codes envoyés à un contact depuis une date : limite les envois abusifs de SMS. */
    long countByContactAndCreeLeAfter(String contact, Instant depuis);

    @Modifying
    @Query("delete from CodeVerification c where c.expireLe < :avant")
    int supprimerExpires(Instant avant);

    @Modifying
    @Query("delete from CodeVerification c where c.utilisateurId = :utilisateurId")
    int supprimerPourUtilisateur(UUID utilisateurId);
}
