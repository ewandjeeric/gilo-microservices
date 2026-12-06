package com.gilo.utilisateurs.entite;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Code de secours à usage unique, utilisable si le téléphone portant l'application TOTP est perdu. */
@Entity
@Table(name = "code_secours")
public class CodeSecours {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID utilisateurId;

    @Column(nullable = false)
    private String empreinte;

    private Instant utiliseLe;

    protected CodeSecours() {
    }

    public CodeSecours(UUID utilisateurId, String empreinte) {
        this.id = UUID.randomUUID();
        this.utilisateurId = utilisateurId;
        this.empreinte = empreinte;
    }

    public void utiliser(Instant maintenant) { utiliseLe = maintenant; }

    public String getEmpreinte() { return empreinte; }
    public Instant getUtiliseLe() { return utiliseLe; }
}
