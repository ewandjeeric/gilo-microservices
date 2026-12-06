package com.gilo.utilisateurs.entite;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Session ouverte sur un appareil. La valeur du jeton n'est jamais stockée, seulement son
 * empreinte SHA-256. Chaque renouvellement remplace le jeton par un nouveau de la même famille ;
 * la réutilisation d'un jeton déjà remplacé trahit un vol et révoque toute la famille.
 */
@Entity
@Table(name = "jeton_renouvellement")
public class JetonRenouvellement {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID utilisateurId;

    @Column(nullable = false, unique = true)
    private String empreinte;

    @Column(nullable = false)
    private UUID famille;

    private String appareil;

    /** La session a été ouverte avec le second facteur (claim amr « otp »). */
    @Column(nullable = false)
    private boolean avecMfa;

    @Column(nullable = false)
    private Instant creeLe;

    @Column(nullable = false)
    private Instant expireLe;

    private Instant remplaceLe;
    private Instant revoqueLe;

    protected JetonRenouvellement() {
    }

    public JetonRenouvellement(UUID utilisateurId, String empreinte, UUID famille, String appareil, boolean avecMfa,
                               Instant creeLe, Instant expireLe) {
        this.id = UUID.randomUUID();
        this.utilisateurId = utilisateurId;
        this.empreinte = empreinte;
        this.famille = famille;
        this.appareil = appareil;
        this.avecMfa = avecMfa;
        this.creeLe = creeLe;
        this.expireLe = expireLe;
    }

    public boolean valide(Instant maintenant) {
        return remplaceLe == null && revoqueLe == null && maintenant.isBefore(expireLe);
    }

    public boolean dejaRemplace() { return remplaceLe != null; }

    public void remplacer(Instant maintenant) { remplaceLe = maintenant; }

    public void revoquer(Instant maintenant) {
        if (revoqueLe == null) {
            revoqueLe = maintenant;
        }
    }

    public UUID getId() { return id; }
    public UUID getUtilisateurId() { return utilisateurId; }
    public UUID getFamille() { return famille; }
    public String getAppareil() { return appareil; }
    public boolean isAvecMfa() { return avecMfa; }
    public Instant getCreeLe() { return creeLe; }
    public Instant getExpireLe() { return expireLe; }
    public Instant getRevoqueLe() { return revoqueLe; }
}
