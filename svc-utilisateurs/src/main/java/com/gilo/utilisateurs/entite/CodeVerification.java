package com.gilo.utilisateurs.entite;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Code à 6 chiffres envoyé par SMS ou e-mail ; seul son empreinte (HMAC) est conservée. */
@Entity
@Table(name = "code_verification")
public class CodeVerification {

    public enum Type { INSCRIPTION, CHANGEMENT_CONTACT, MOT_DE_PASSE_OUBLIE }

    public static final int TENTATIVES_MAX = 5;

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type;

    /** Vide pour une demande de mot de passe oublié sur un identifiant inconnu (réponse identique). */
    private UUID utilisateurId;

    @Column(nullable = false)
    private String contact;

    @Column(nullable = false)
    private String codeHache;

    @Column(nullable = false)
    private Instant expireLe;

    @Column(nullable = false)
    private int tentatives;

    private Instant utiliseLe;

    @Column(nullable = false)
    private Instant creeLe;

    protected CodeVerification() {
    }

    public CodeVerification(Type type, UUID utilisateurId, String contact, String codeHache, Instant expireLe,
                            Instant creeLe) {
        this.id = UUID.randomUUID();
        this.type = type;
        this.utilisateurId = utilisateurId;
        this.contact = contact;
        this.codeHache = codeHache;
        this.expireLe = expireLe;
        this.creeLe = creeLe;
    }

    public boolean utilisable(Instant maintenant) {
        return utiliseLe == null && tentatives < TENTATIVES_MAX && maintenant.isBefore(expireLe);
    }

    public void echec() { tentatives++; }

    public void utiliser(Instant maintenant) { utiliseLe = maintenant; }

    public UUID getId() { return id; }
    public Type getType() { return type; }
    public UUID getUtilisateurId() { return utilisateurId; }
    public String getContact() { return contact; }
    public String getCodeHache() { return codeHache; }
    public Instant getExpireLe() { return expireLe; }
    public int getTentatives() { return tentatives; }
    public Instant getCreeLe() { return creeLe; }
}
