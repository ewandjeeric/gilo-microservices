package com.gilo.utilisateurs.entite;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Étape intermédiaire d'une connexion avec MFA : le mot de passe est correct, il reste à saisir
 * le code. L'identifiant du défi est remis à l'application (valable 5 minutes, 5 essais) ; ce
 * n'est pas un jeton d'accès et il n'ouvre aucune API.
 */
@Entity
@Table(name = "defi_mfa")
public class DefiMfa {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID utilisateurId;

    private String appareil;

    @Column(nullable = false)
    private Instant expireLe;

    @Column(nullable = false)
    private int tentatives;

    protected DefiMfa() {
    }

    public DefiMfa(UUID utilisateurId, String appareil, Instant expireLe) {
        this.id = UUID.randomUUID();
        this.utilisateurId = utilisateurId;
        this.appareil = appareil;
        this.expireLe = expireLe;
    }

    public boolean utilisable(Instant maintenant) {
        return tentatives < 5 && maintenant.isBefore(expireLe);
    }

    public void echec() { tentatives++; }

    public UUID getId() { return id; }
    public UUID getUtilisateurId() { return utilisateurId; }
    public String getAppareil() { return appareil; }
}
